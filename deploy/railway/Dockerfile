FROM eclipse-temurin:17-jre
WORKDIR /app
COPY dituvippro-server.jar ./dituvippro-server.jar
EXPOSE 5000/tcp
CMD ["java", "-Dfile.encoding=UTF-8", "-Xmx192m", "-jar", "dituvippro-server.jar"]
