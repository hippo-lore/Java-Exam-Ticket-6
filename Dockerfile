FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY src/main/java ./src/main/java
COPY src/main/resources ./src/main/resources
RUN mkdir -p build/classes && \
    javac --add-modules jdk.httpserver -encoding UTF-8 -d build/classes \
      src/main/java/model/*.java src/main/java/service/*.java \
      src/main/java/Main.java src/main/java/WebServer.java && \
    cp -R src/main/resources/. build/classes/

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/build/classes ./classes
ENV PORT=8080
ENV STUDENTS_FILE=/var/data/students.txt
EXPOSE 8080
CMD ["java", "--add-modules", "jdk.httpserver", "-cp", "classes", "WebServer"]
