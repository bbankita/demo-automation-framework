FROM maven:3.9-eclipse-temurin-11

WORKDIR /tests

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src

# Runs when the container starts, not at build time: the tests need Conduit, Postgres and the Grid.
# Arguments after the image name in `docker run` replace this, e.g. to pass tags.
CMD ["mvn", "-B", "test"]
