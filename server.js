const http = require("http");
const fs = require("fs");
const path = require("path");
const net = require("net");
const { WebSocketServer } = require("ws");

const PORT = 3000;
const JAVA_HOST = "127.0.0.1";
const JAVA_PORT = 5050;

const server = http.createServer((req, res) => {
  const filePath = path.join(__dirname, "public", "index.html");

  fs.readFile(filePath, (err, content) => {
    if (err) {
      res.writeHead(500);
      res.end("Could not load CampusConnect interface.");
      return;
    }

    res.writeHead(200, { "Content-Type": "text/html; charset=utf-8" });
    res.end(content);
  });
});

const wss = new WebSocketServer({ server });

wss.on("connection", (ws) => {
  const javaSocket = net.createConnection({
    host: JAVA_HOST,
    port: JAVA_PORT
  });

  let buffer = Buffer.alloc(0);
  let closed = false;

  function sendToBrowser(message) {
    if (ws.readyState === ws.OPEN) {
      ws.send(message);
    }
  }

  function closeConnection() {
    if (closed) return;
    closed = true;
    javaSocket.destroy();
    if (ws.readyState === ws.OPEN) ws.close();
  }

  javaSocket.on("connect", () => {
    sendToBrowser("BRIDGE_CONNECTED");
  });

  javaSocket.on("data", (chunk) => {
    buffer = Buffer.concat([buffer, chunk]);

    while (buffer.length >= 2) {
      const length = buffer.readUInt16BE(0);

      if (buffer.length < length + 2) break;

      const message = buffer.subarray(2, length + 2).toString("utf8");
      buffer = buffer.subarray(length + 2);
      sendToBrowser(message);
    }
  });

  javaSocket.on("error", () => {
    sendToBrowser("ERROR|Could not connect to the Java server. Check that it is running.");
    closeConnection();
  });

  javaSocket.on("close", () => {
    if (!closed) {
      closed = true;
      if (ws.readyState === ws.OPEN) ws.close();
    }
  });

  ws.on("message", (data) => {
    if (javaSocket.destroyed || !javaSocket.writable) return;

    const message = data.toString();
    const payload = Buffer.from(message, "utf8");
    const header = Buffer.alloc(2);

    header.writeUInt16BE(payload.length, 0);
    javaSocket.write(Buffer.concat([header, payload]));
  });

  ws.on("close", closeConnection);
  ws.on("error", closeConnection);
});

server.listen(PORT, "0.0.0.0", () => {
  console.log(`CampusConnect web interface running on port ${PORT}`);
});
