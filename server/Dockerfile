FROM eclipse-temurin:17-jdk AS build
WORKDIR /src
COPY app/src/main/java/com/ahmednasr/velvetcuetour/Engine.java app/src/main/java/com/ahmednasr/velvetcuetour/PocketGeometry.java app/src/main/java/com/ahmednasr/velvetcuetour/ModRules.java app/src/main/java/com/ahmednasr/velvetcuetour/MatchState.java server/WorldServer.java server/WorldAccounts.java ./
RUN javac -d /out Engine.java PocketGeometry.java ModRules.java MatchState.java WorldServer.java WorldAccounts.java
FROM eclipse-temurin:17-jre
COPY --from=build /out /app
RUN mkdir /data && chown 10001:10001 /data
USER 10001:10001
ENV BIND=0.0.0.0 PORT=8080 WORLD_DATA=/data
VOLUME ["/data"]
EXPOSE 8080
ENTRYPOINT ["java","-Xmx128m","-cp","/app","com.ahmednasr.velvetcuetour.WorldServer"]
