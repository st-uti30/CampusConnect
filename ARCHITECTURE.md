# Architecture and Design

## Overview
CampusConnect uses a central server architecture. Each desktop client connects to the server through TCP. The server creates one handler thread per connected client. Authenticated messages are stored in SQLite and broadcast to connected clients.

## Components
1. Swing client: collects credentials and messages, displays chat history and server events.
2. TCP server: accepts client connections, parses protocol commands, authenticates users and broadcasts messages.
3. Database layer: creates `users` and `messages` tables and performs parameterized SQL operations.

## Database schema
- `users(username PRIMARY KEY, salt, password_hash, created_at)`
- `messages(id PRIMARY KEY, username, message, sent_at)`

## Design decisions
- TCP provides ordered, reliable byte-stream communication.
- `DataInputStream.readUTF` and `DataOutputStream.writeUTF` provide message framing for this implementation.
- A thread per client allows multiple clients to communicate concurrently.
- SQLite avoids requiring a separate database server for a classroom demonstration.
- Prepared statements protect database operations against SQL injection.
- PBKDF2-HMAC-SHA256 with a unique random salt is used for password hashing.

## Main pseudocode
SERVER:
1. Initialize database.
2. Open ServerSocket on port 5050.
3. While server is running:
   a. Accept a client.
   b. Create a handler and run it on a new thread.
4. Handler reads commands:
   a. REGISTER: validate and create account.
   b. LOGIN: verify credentials and send recent history.
   c. MESSAGE: validate, store and broadcast.
   d. LOGOUT/disconnect: close connection and notify others.

CLIENT:
1. Display Swing login/chat window.
2. Connect to server when user registers or logs in.
3. Send the selected protocol command.
4. Listen for server packets on a background thread.
5. Update the GUI on Swing's event-dispatch thread.
6. Send messages only after successful login.
