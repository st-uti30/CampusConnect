# User Manual

1. Install Java JDK 17+ and Maven.
2. Extract the ZIP and open a terminal in the CampusConnect folder.
3. Start the server using the command in README.md.
4. Open a second terminal and start a client.
5. Enter a username and password, then select Register.
6. After the server confirms registration, select Login.
7. Start another client instance and register/log in as another user.
8. Type a message in the bottom field and press Enter or Send.
9. Close the client window to disconnect.

Troubleshooting:
- "Cannot connect": ensure the server is running and port 5050 is not blocked.
- Maven dependency error: check internet access and rerun `mvn clean package`.
- Username exists: choose another username.
- Login rejected: check username/password and register first.
