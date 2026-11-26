FROM eclipse-temurin:17-jdk AS build
WORKDIR /src
COPY app/src/main/java/com/ahmednasr/velvetcuetour/Engine.java app/src/main/java/com/ahmednasr/velvetcuetour/MatchState.java server/WorldServer.java ./
RUN javac -d /out Engine.java MatchState.java WorldServer.java
FROM eclipse-temurin:17-jre
COPY --from=build /out /app
USER 10001:10001
ENV BIND=0.0.0.0 PORT=8080
EXPOSE 8080
ENTRYPOINT ["java","-Xmx128m","-cp","/app","com.ahmednasr.velvetcuetour.WorldServer"]
