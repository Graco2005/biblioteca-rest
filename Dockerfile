FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

COPY dist/catalogo.jar ./dist/catalogo.jar
COPY lib/gson-2.13.2.jar ./lib/gson-2.13.2.jar
COPY web ./web

EXPOSE 8081

CMD ["java", "-jar", "dist/catalogo.jar"]

