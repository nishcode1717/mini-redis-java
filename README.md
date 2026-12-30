
# Mini Redis — Java

A lightweight, Redis-inspired key-value server built from scratch using Java.

## Features

- TCP client-server communication using Java Sockets
- RESP protocol parsing
- PING, SET, GET, DEL and EXISTS commands
- TTL-based key expiration
- Multithreaded client handling
- File-based data persistence
- Shared locking for thread safety

## Tech Stack

- Java 21
- TCP Sockets
- Java Threads
- HashMap
- RESP Protocol

## Project Structure

mini-redis/
├── src/
│   ├── Main.java
│   └── RespParser.java
├── data/
├── out/
├── .gitignore
└── README.md

## How to Run

### 1. Compile

```bash
mkdir -p out
javac -d out src/*.java
```

### 2. Start the server

```bash
java -cp out Main
```

### 3. Connect using Netcat

```bash
nc localhost 6379
```

## Supported Commands

| Command | Description |
|---|---|
| PING | Test server connection |
| SET key value | Store a value |
| GET key | Retrieve a value |
| DEL key | Delete a key |
| EXISTS key | Check if a key exists |
| SET key value EX seconds | Store a value with expiry |

## Learning Outcomes

Built to understand TCP networking, client-server architecture, protocol parsing, multithreading, concurrency and file persistence.
