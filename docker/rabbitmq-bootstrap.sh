#!/bin/sh
set -eu

: "${RABBITMQ_ERLANG_COOKIE:?Set RABBITMQ_ERLANG_COOKIE}"
cookie=/var/lib/rabbitmq/.erlang.cookie
umask 077

if [ -e "$cookie" ]; then
    if [ ! -f "$cookie" ] || [ -L "$cookie" ] || [ "$(cat "$cookie")" != "$RABBITMQ_ERLANG_COOKIE" ]; then
        echo "The configured Erlang cookie must match the existing volume" >&2
        exit 1
    fi
else
    ( set -C; printf '%s' "$RABBITMQ_ERLANG_COOKIE" > "$cookie" )
fi

# RabbitMQ runs unprivileged, including when the volume has just been created.
chown rabbitmq:rabbitmq "$cookie"
chmod 0400 "$cookie"
exec docker-entrypoint.sh "$@"
