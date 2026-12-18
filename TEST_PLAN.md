# CampusConnect Test Plan

| ID | Test | Steps | Expected result |
|---|---|---|---|
| T01 | Server startup | Run ChatServer | Server listens on TCP port 5050 |
| T02 | Register new user | Open client, enter unique username and password, click Register | Server confirms registration |
| T03 | Duplicate registration | Register the same username again | Error: username already exists |
| T04 | Invalid registration | Use short password or invalid username | Validation error |
| T05 | Successful login | Log in using registered credentials | Client enters logged-in state |
| T06 | Invalid login | Enter incorrect password | Error shown; login rejected |
| T07 | Message broadcast | Log in from two clients and send a message from one | Both clients receive the message |
| T08 | Message persistence | Send a message, restart server, log in again | Recent message appears in history |
| T09 | Empty message | Send only spaces | Client does not send an empty message |
| T10 | Message length | Attempt message longer than 500 characters | Server rejects it |
| T11 | Multiple clients | Start three client instances | Server handles concurrent connections |
| T12 | Server unavailable | Stop server and attempt connection | Client shows connection failure |
| T13 | Client disconnect | Close one client | Other clients receive a departure notice |
| T14 | Database creation | Start server in a clean folder | SQLite database and tables are created |

## Test execution record
Fill the Actual Result and Pass/Fail columns after running each test. Do not claim a test passed until your group has executed it.

| ID | Actual result | Pass/Fail | Tester | Date |
|---|---|---|---|---|
| T01-T14 | To be completed during execution | Pending | Group | __________ |
