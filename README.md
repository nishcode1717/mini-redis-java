
# Mini Redis Server in Java

A lightweight, Redis-inspired in-memory key-value server built using Java 21 and TCP sockets.

## Features

- TCP client-server communication
- RESP command parsing
- PING, SET, GET, DEL and EXISTS commands
- Key expiration using TTL
- Multiple client connections using Java threads
- Thread-safe database operations using synchronization
- File-based persistence using Base64 encoding
- Data restoration after server restart
- Automated testing using JUnit 5

## Tech Stack

- Java 21
- TCP Sockets
- Java Collections (HashMap)
- Multithreading
- JUnit 5
- RESP Protocol

## Project Structure

mini-redis/
├── src/
│   ├── Main.java
│   ├── RespParser.java
│   └── RedisCommands.java
├── test/
│   ├── RespParserTest.java
│   ├── RedisCommandsTest.java
│   └── ConcurrencyTest.java
├── lib/
├── data/
├── out/
├── .gitignore
└── README.md

## How to Run

### 1. Compile

```bash
javac -d out src/*.java
```

### 2. Start the server

```bash
java -cp out Main
```

Server runs on port 6379.

## Supported Commands

| Command | Description |
|---|---|
| PING | Checks server connection |
| SET key value | Stores a value |
| SET key value EX seconds | Stores a value with expiry |
| GET key | Retrieves a value |
| DEL key | Deletes a key |
| EXISTS key | Checks whether a key exists |

## Testing

JUnit Platform Console Standalone is used for automated tests.

### Compile tests

```bash
javac -cp "lib/junit-platform-console-standalone-1.11.4.jar" -d out src/*.java test/*.java
```

### Run all tests

```bash
java -jar lib/junit-platform-console-standalone-1.11.4.jar execute --class-path out --scan-class-path
```

## Learning Outcomes

This project helped explore:

- TCP networking and client-server architecture
- RESP protocol parsing
- Java multithreading
- Thread synchronization
- Key expiration and TTL
- File persistence
- Unit testing with JUnit
