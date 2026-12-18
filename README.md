# CampusConnect

A Java Swing + TCP socket client/server student chat application with SQLite persistence.

## Requirements
- Java JDK 17 or later
- Apache Maven 3.8+
- Internet access on the first Maven build to download the SQLite JDBC dependency

## Run
Open a terminal in this folder.

1. Build:
   `mvn clean package`
2. Start the server (Terminal 1):
   `mvn exec:java -Dexec.mainClass=com.campusconnect.ChatServer`
3. Start a client (Terminal 2):
   `mvn exec:java -Dexec.mainClass=com.campusconnect.ChatClient`
4. Start another client in a third terminal to demonstrate multiple users.

The server creates `campusconnect.db` in its working directory automatically. Keep the server running while clients are connected. For another computer on the same network, replace `localhost` in the client with the server computer's LAN IP and allow TCP port 5050 through the firewall.

## First use
Register a username (3-20 letters, digits or underscores) and password (at least 6 characters), then log in. Send a message in the bottom field. Messages are broadcast to all logged-in clients and stored in SQLite.

## Project structure
- `ChatServer.java`: accepts concurrent TCP clients and routes messages.
- `ChatClient.java`: Swing GUI and socket client.
- `Database.java`: SQLite tables, registration, authentication and message history.
- `pom.xml`: Java/Maven project configuration.

## Protocol
Each packet is a Java `DataInputStream/DataOutputStream` UTF message.
- Client -> server: `REGISTER|username|password`
- Client -> server: `LOGIN|username|password`
- Client -> server: `MESSAGE|text`
- Client -> server: `LOGOUT`
- Server -> client: `INFO|text`, `OK|text`, `ERROR|text`, `LOGIN_OK|username`, `HISTORY|entries`, `CHAT|username|text`, `SYSTEM|text`

## Security and limitations
Passwords are stored as salted PBKDF2-HMAC-SHA256 hashes, not plaintext. SQL statements use prepared statements. Usernames and message lengths are validated. This teaching/demo version uses unencrypted TCP; do not expose it to the public internet or send real credentials. A production deployment should add TLS, stronger session controls, rate limiting and administrator moderation.

## Testing
See `TEST_PLAN.md` and `Report.PDF` in the submission package.

## Browser Interface
The application also provides a browser-based interface using HTML, CSS, JavaScript, Node.js and WebSockets. The Node.js bridge connects browser clients to the Java TCP server on port 5050. The browser interface is served on port 3000.

## Additional Testing
Registration, login, multiple users, two-way real-time messaging, message history, SQLite tables and password hashing were tested successfully.
