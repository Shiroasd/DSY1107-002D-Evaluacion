#!/usr/bin/env bash
set -euo pipefail

mode=${1:-validate}
env_file=${2:?Usage: bash docker/cloudstock-aws.sh validate /path/to/cloud.env}
base=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
compose=(docker compose --project-name cloudstock-aws-f8 --env-file "$env_file"
  -f "$base/docker-compose.deploy.yml" -f "$base/docker-compose.aws.yml" --profile admin)

# Inspect the resolved Compose model locally without printing interpolated secrets.
"${compose[@]}" config --format json | "${PYTHON:-python3}" -c '
import json, sys
from urllib.parse import parse_qs, urlsplit

services = json.load(sys.stdin)["services"]
backend = services["backend"]
url = backend["environment"]["SPRING_DATASOURCE_URL"]
parsed = urlsplit(url.removeprefix("jdbc:"))
options = parse_qs(parsed.query)
if not (
    url.startswith("jdbc:postgresql://")
    and parsed.hostname and parsed.hostname.endswith(".rds.amazonaws.com")
    and parsed.username is None
    and parsed.password is None
    and options.get("sslmode") == ["verify-full"]
    and options.get("sslrootcert") == ["/run/cloudstock/rds-ca.pem"]
):
    sys.exit("Expected RDS JDBC with verify-full and the mounted CA bundle")
for name, service in services.items():
    for port in service.get("ports", []):
        if port.get("host_ip") != "127.0.0.1":
            sys.exit(f"Non-loopback port published by {name}")
for name in ["kafka1", "kafka2", "kafka3", "zookeeper", "zookeeper2", "zookeeper3", "rabbit1", "rabbit2"]:
    if services[name].get("ports"):
        sys.exit(f"Broker or ZooKeeper port published by {name}")
if "postgres" in services or "frontend" in services:
    sys.exit("The AWS backend project must use RDS and a separate frontend host")
print("AWS Compose validated")
'

case "$mode" in
  validate) ;;
  up) "${compose[@]}" up -d --wait ;;
  *) echo "Supported modes: validate, up" >&2; exit 2 ;;
esac
