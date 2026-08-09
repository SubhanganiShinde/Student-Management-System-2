FROM eclipse-temurin:17-jdk

WORKDIR /app

COPY . .

RUN javac *.java

EXPOSE 8081

CMD ["java", "Main"]