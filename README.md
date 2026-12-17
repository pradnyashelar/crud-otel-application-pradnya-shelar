# Observability Skeleton 

## Setup

1. Clone repository and cd into project directory.
2. Verify Java and Maven:
   java -version
   mvn -v
3. Build:
   mvn clean package
4. Run:
   mvn spring-boot:run

Application runs on http://localhost:8080

## Exposed Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST   | /users   | Create a user. Request JSON: {"name":"...","email":"..."}. Returns 201 and created user. |
| GET    | /users/{id} | Retrieve a user by id. Returns 200 and user, or 404 if not found. |
| DELETE | /users/{id} | Delete a user by id. Returns 204 on success, or 404 if not found. |

Example curl commands:

Create user:
curl -i -X POST http://localhost:8080/users \
  -H "Content-Type: application/json" \
  -d '{"name":"Alice","email":"alice@example.com"}'

Get user:
curl -i http://localhost:8080/users/1

Delete user:
curl -i -X DELETE http://localhost:8080/users/1


### README Update
- how to build and run the application
Download the code, open it using your favourite editor, let the mmavenn install all related dependencies.
- how to run it with the OpenTelemetry Java Agent?
1. Download opentelemetry-javaagent.jar usinng command
`HOST="repo1.maven.org"
PATH_JAR="maven2/io/opentelemetry/javaagent/opentelemetry-javaagent/2.11.0/opentelemetry-javaagent-2.11.0.jar"
curl -fL "https://${HOST}/${PATH_JAR}" -o opentelemetry-javaagent.jar`

2. Check if the jar is downloaded correctly using following command
`ls -lh opentelemetry-javaagent.jar` it should show size greater than 20M.

3. Open run configuration of ide
In my case launch.json of vs code and append following line in it
            "vmArgs": "-javaagent:${workspaceFolder}/opentelemetry-javaagent.jar -Dotel.javaagent.configuration-file=${workspaceFolder}/src/main/resources/application.properties -Dotel.instrumentation.jdbc.enabled=false"
4. Run app in debug mode

- required OpenTelemetry configuration
  Login to grafana cloud -> open OpenTelemetry and generate token
  Append your token in section # OpenTelemetry settings (used by fallback SDK and -Dotel.* flags) inside application.properties.

- example commands for generating API traffic
   open Postman and 
   1. Create Get request `http://localhost:8080/users/1`
   2. Create Delete request `http://localhost:8080/users/1`
   3. Create Post request `http://localhost:8080/users` with jsonn
   {
      "name": "ram",
      "email": "ram@gmail.come"
   }
- where to view traces, metrics, and logs
In grafana cloud you can see these in slide menu -> Drilldown -> Logs/Traces/Metrics

- a short explanation of your manual vs automatic instrumentation
Automatic instrumentation captures framework-level HTTP traffic without code changes, while manual instrumentation captures custom business operations, domain metrics, and correlated logs inside UserService.
Automic Instrumentation runs through OpenTelemetry Java Agent (-javaagent) where manual runns through UserService
Automic Instrumentation needs zero code where manual need explicit Tracer, Meter, and Logger code
