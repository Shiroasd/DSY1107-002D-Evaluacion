FROM maven:3.9.8-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml ./
COPY src/main ./src/main
RUN mvn -B -ntp -Dmaven.test.skip=true package

FROM eclipse-temurin:21-jre-noble
WORKDIR /app
COPY --from=build /build/target/inventory-backend-1.0.0.jar ./app.jar
ENV PORT=8080 SPRING_PROFILES_ACTIVE=prod
USER 10001:10001
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=4s --start-period=45s \
  CMD bash -ec 'exec 3<>/dev/tcp/127.0.0.1/${PORT}; printf "GET /healthz HTTP/1.0\r\n\r\n" >&3; read -r protocol status rest <&3; test "$status" = 200'
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
