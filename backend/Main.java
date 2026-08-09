import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Main.java
 * -----------------------------------------------------
 * This is the entry point of the backend application.
 *
 * It starts a small web server (using classes that are already
 * built into the Java Development Kit - no external framework such
 * as Spring is used) and exposes a few URLs ("endpoints") that the
 * HTML/JavaScript frontend can call using fetch().
 *
 * Endpoints:
 *   GET    /api/students             -> list all students
 *   GET    /api/students/search?q=x  -> search by id/name
 *   POST   /api/students             -> add a new student
 *   PUT    /api/students/{id}        -> update a student
 *   DELETE /api/students/{id}        -> delete a student
 *
 * All responses are sent back as JSON text so JavaScript can easily
 * read them with response.json().
 */
public class Main {

    // Shared StudentManager - the same instance is used for every
    // incoming request, so all requests see the same data.
    private static final StudentManager manager = new StudentManager();

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8081"));

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        // Every request whose path starts with "/api/students" is sent
        // to our StudentHandler below.
        server.createContext("/api/students", new StudentHandler());

        server.setExecutor(null); // use the default single-threaded executor
        server.start();

        System.out.println("=================================================");
        System.out.println(" Student Management System backend is running!");
        System.out.println(" Listening on: http://localhost:" + port);
        System.out.println(" Try it:       http://localhost:" + port + "/api/students");
        System.out.println(" Press CTRL+C to stop the server.");
        System.out.println("=================================================");
    }

    /**
     * Handles every HTTP request that comes in for /api/students...
     * This is where we look at the HTTP method (GET/POST/PUT/DELETE)
     * and the URL path to decide what to do.
     */
    static class StudentHandler implements HttpHandler {

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();       // e.g. /api/students/S101
            String query = exchange.getRequestURI().getQuery();     // e.g. q=riya

            // Allow the browser (running from file:// or a different port)
            // to call this API. Without these CORS headers, the browser
            // blocks the fetch() call for security reasons.
            exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
            exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");

            try {
                // Browsers send an OPTIONS "preflight" request before
                // POST/PUT/DELETE. We just say "OK" with no body.
                if (method.equals("OPTIONS")) {
                    sendResponse(exchange, 204, "");
                    return;
                }

                if (method.equals("GET") && path.equals("/api/students")) {
                    handleGetAll(exchange);

                } else if (method.equals("GET") && path.equals("/api/students/search")) {
                    handleSearch(exchange, query);

                } else if (method.equals("POST") && path.equals("/api/students")) {
                    handleAdd(exchange);

                } else if (method.equals("PUT") && path.matches("/api/students/.+")) {
                    String id = extractIdFromPath(path);
                    handleUpdate(exchange, id);

                } else if (method.equals("DELETE") && path.matches("/api/students/.+")) {
                    String id = extractIdFromPath(path);
                    handleDelete(exchange, id);

                } else {
                    sendResponse(exchange, 404, "{\"error\":\"Unknown endpoint\"}");
                }

            } catch (StudentNotFoundException e) {
                sendResponse(exchange, 404, "{\"error\":\"" + e.getMessage() + "\"}");
            } catch (DuplicateStudentException e) {
                sendResponse(exchange, 409, "{\"error\":\"" + e.getMessage() + "\"}");
            } catch (Exception e) {
                // Catch-all so a single bad request never crashes the server.
                sendResponse(exchange, 400, "{\"error\":\"Bad request: " + e.getMessage() + "\"}");
            }
        }

        // ---------- Individual endpoint handlers ----------

        private void handleGetAll(HttpExchange exchange) throws IOException {
            List<Student> all = manager.getAllStudents();
            sendResponse(exchange, 200, toJsonArray(all));
        }

        private void handleSearch(HttpExchange exchange, String query) throws IOException {
            String q = "";
            if (query != null) {
                // query looks like "q=riya" - grab the value after "q="
                for (String param : query.split("&")) {
                    String[] kv = param.split("=", 2);
                    if (kv.length == 2 && kv[0].equals("q")) {
                        q = java.net.URLDecoder.decode(kv[1], StandardCharsets.UTF_8);
                    }
                }
            }
            List<Student> results = manager.search(q);
            sendResponse(exchange, 200, toJsonArray(results));
        }

        private void handleAdd(HttpExchange exchange) throws IOException, DuplicateStudentException {
            String body = readBody(exchange);
            Student student = studentFromJson(body);
            manager.addStudent(student);
            sendResponse(exchange, 201, student.toJSON());
        }

        private void handleUpdate(HttpExchange exchange, String id) throws IOException, StudentNotFoundException {
            String body = readBody(exchange);
            Student updated = studentFromJson(body);
            manager.updateStudent(id, updated);
            sendResponse(exchange, 200, manager.findById(id).toJSON());
        }

        private void handleDelete(HttpExchange exchange, String id) throws IOException, StudentNotFoundException {
            manager.deleteStudent(id);
            sendResponse(exchange, 200, "{\"message\":\"Student " + id + " deleted\"}");
        }

        // ---------- Small helper methods ----------

        /** Pulls the {id} part out of a path like /api/students/S101 */
        private String extractIdFromPath(String path) {
            String[] parts = path.split("/");
            return java.net.URLDecoder.decode(parts[parts.length - 1], StandardCharsets.UTF_8);
        }

        /** Reads the raw text body of a POST/PUT request. */
        private String readBody(HttpExchange exchange) throws IOException {
            return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        }

        /** Sends text back to the browser with the given HTTP status code. */
        private void sendResponse(HttpExchange exchange, int statusCode, String body) throws IOException {
            exchange.getResponseHeaders().add("Content-Type", "application/json; charset=UTF-8");
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            if (bytes.length == 0) {
                // -1 tells the server "no response body at all" (used for
                // the 204 No Content reply to OPTIONS preflight requests).
                exchange.sendResponseHeaders(statusCode, -1);
            } else {
                exchange.sendResponseHeaders(statusCode, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
            }
        }

        /** Joins a list of students into one JSON array string, e.g. [ {...}, {...} ] */
        private String toJsonArray(List<Student> list) {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < list.size(); i++) {
                sb.append(list.get(i).toJSON());
                if (i < list.size() - 1) sb.append(",");
            }
            sb.append("]");
            return sb.toString();
        }

        /**
         * Turns the raw JSON text sent by the browser (e.g. from
         * JSON.stringify(...) in script.js) back into a Student object.
         * We do this manually with regular expressions since we are not
         * allowed to use an external JSON library - this keeps things
         * "Core Java" and is fine because we always know exactly which
         * fields to expect.
         */
        private Student studentFromJson(String json) {
            String id = extractString(json, "id");
            String name = extractString(json, "name");
            String email = extractString(json, "email");
            String phone = extractString(json, "phone");
            String course = extractString(json, "course");
            int marks1 = extractInt(json, "marks1");
            int marks2 = extractInt(json, "marks2");
            int marks3 = extractInt(json, "marks3");
            return new Student(id, name, email, phone, course, marks1, marks2, marks3);
        }

        private String extractString(String json, String key) {
            Pattern p = Pattern.compile("\"" + key + "\"\\s*:\\s*\"(.*?)\"");
            Matcher m = p.matcher(json);
            return m.find() ? m.group(1) : "";
        }

        private int extractInt(String json, String key) {
            Pattern p = Pattern.compile("\"" + key + "\"\\s*:\\s*(-?\\d+)");
            Matcher m = p.matcher(json);
            return m.find() ? Integer.parseInt(m.group(1)) : 0;
        }
    }
}