# In-Memory File System V2 -- LLD
## Table of Contents
- [1. Domain Notes](#1-domain-notes)
- [2. Requirements](#2-requirements)
- [3. Core Entities (Top-Down)](#3-core-entities-top-down)
- [4. Entity Details](#4-entity-details)
- [5. Interaction Flows](#5-interaction-flows)
- [6. Concurrency](#6-concurrency)
---
## 1. Domain Notes
```
V2 turns the V1 tree into an interactive shell. What V2 adds over V1:
  1. Command Pattern: each shell command is a class implementing Command
     (mkdir, touch, cd, pwd, ls, cat, echo). The Shell maps names to commands.
  2. Shell: parses a text line, looks up the command, runs it, and prints
     "Error: <message>" for any RuntimeException.
  3. Current directory: FileSystem keeps a currentDirectory (starts at root),
     changed by cd.
  4. Path resolution: resolvePath handles absolute (/a/b), relative (a/b),
     "." and ".." segments. V1 supported absolute paths only.
  5. Strategy Pattern for ls: ListingStrategy with SimpleListing (names) and
     DetailedListing (type, size, date, name) chosen by the "-l" flag.
  6. echo "text" > file writes content to an EXISTING file.
  7. pwd builds the path by walking parent pointers up to root.
Model renamed/changed vs V1:
  Node -> FileSystemNode (same fields: name, parent, createdAt, isDirectory()).
  Directory children: ConcurrentHashMap -> plain HashMap (no locking).
  Directory.hasChild removed; File and Directory keep addChild/getChild/getChildren.
  FileSystem no longer has makeDirectory/touch/cat; those moved into commands.
Same as V1: root "/" has a null parent, names are unique per directory
  (addChild throws "Already Exists: <name>"), File content starts as "".
Errors are RuntimeExceptions; the Shell catches them and prints a message.
Main runs a scripted demo; there is no interactive input loop.
```
---
## 2. Requirements
### Functional
1. `mkdir <path>` creates a directory (absolute or relative path)
2. `touch <path>` creates an empty file
3. `cd <path>` changes the current directory (supports `..`, `.`, absolute, relative)
4. `pwd` prints the current absolute path
5. `ls` lists the current directory; `ls -l` shows type, size, date, name
6. `cat <file>` prints file content
7. `echo "text" > <file>` replaces the content of an existing file
8. Unknown commands and failures print a message instead of crashing
### Non-Functional
1. Command Pattern: adding a command = one new class + one registration line
2. Strategy Pattern: adding a listing format = one new class
3. Shell and FileSystem are decoupled (commands receive the FileSystem and args)
4. Path logic is centralized in FileSystem
---
## 3. Core Entities (Top-Down)
```
Shell (parse input, dispatch, error reporting)
  |-- Map<String, Command> commands                       <-- Command Pattern
  |     |-- MkdirCommand, TouchCommand, CdCommand, PwdCommand
  |     +-- LsCommand, CatCommand, EchoCommand
  +-- FileSystem (root, currentDirectory, resolvePath, resolveParentAndName, getCurrentPath)
        +-- FileSystemNode (abstract)                     <-- Composite Pattern
              |-- Directory (children : HashMap<String, FileSystemNode>)
              +-- File      (content : String)
ListingStrategy (interface)                               <-- Strategy Pattern
  |-- SimpleListing   (names joined by two spaces)
  +-- DetailedListing (type, size, created date, name)
```
---
## 4. Entity Details
### FileSystemNode (abstract; was Node in V1)
| Field/Method | Description |
|---|---|
| `final String name` | Node name |
| `Directory parent` | Parent (null for root) |
| `final LocalDateTime createdAt` | Set at construction |
| `getName()`, `getParent()`, `setParent(parent)`, `getCreatedAt()` | Accessors |
| `isDirectory() -> boolean` | Abstract |
### Directory (extends FileSystemNode)
| Field/Method | Description |
|---|---|
| `Map<String, FileSystemNode> children` | `HashMap` keyed by name |
| `addChild(node)` | Sets parent, `putIfAbsent`; throws `Already Exists: <name>` on duplicate |
| `getChild(name) -> FileSystemNode` | Child or null |
| `getChildren()` | The children map |
| `isDirectory()` | true |
### File (extends FileSystemNode)
| Field/Method | Description |
|---|---|
| `String content` | Starts as `""` |
| `getContent()`, `setContent(content)` | Read / replace |
| `getSize() -> int` | `content.length()` |
| `isDirectory()` | false |
### FileSystem
| Field/Method | Description |
|---|---|
| `final Directory root` | Root `"/"` |
| `Directory currentDirectory` | Starts at root; `getCurrentDirectory()` / `setCurrentDirectory(dir)` |
| `getRoot()` | Returns root |
| `resolvePath(path) -> FileSystemNode` | Start at root if path begins with `/`, else at currentDirectory. Skip empty and `.`; `..` moves to parent (stays at root if no parent); other segments need a Directory current and an existing child |
| `resolveParentAndName(path) -> Object[]` | Splits at the last `/`: no slash -> parent `.` (current dir); slash at 0 -> parent `/`; else parent = text before the slash. Returns `[Directory parent, String childName]`; throws if the parent is not a directory |
| `getCurrentPath() -> String` | `"/"` for root; else walks parents up to root prepending `/name` |
### Command (interface)
| Field/Method | Description |
|---|---|
| `execute(FileSystem fs, String[] args)` | Runs the command; throws RuntimeException on failure |
### Concrete commands
| Command | Behavior | Errors |
|---|---|---|
| `MkdirCommand` | `resolveParentAndName(args[0])`, then `parent.addChild(new Directory(name, parent))` | `Usage: mkdir <path>`, `Already Exists: <name>`, `Not found: <part>` |
| `TouchCommand` | Same, adds `new File(name, parent)` | `Usage: touch <path>`, `Already Exists: <name>` |
| `CdCommand` | `resolvePath(args[0])`; must be a Directory; `fs.setCurrentDirectory(dir)` | `Usage: cd <path>`, `Not a directory: <path>`, `Not found: <part>` |
| `PwdCommand` | Prints `fs.getCurrentPath()` | none |
| `LsCommand` | `-l` as first arg -> DetailedListing else SimpleListing; prints `strategy.format(currentDirectory.getChildren())` | none |
| `CatCommand` | `resolvePath(args[0])`; prints content | `Usage: cat <file>`, `Is a directory: <path>`, `Not found: <part>` |
| `EchoCommand` | `args[0]` = content, `args[1]` = file; `resolvePath(file).setContent(content)` | `Usage: echo <content> > <file>`, `Is a directory: <path>`, `Not found: <part>` |
### Shell
| Field/Method | Description |
|---|---|
| `FileSystem fileSystem` | Target file system |
| `Map<String, Command> commands` | HashMap filled in the constructor with the 7 commands |
| `execute(input)` | parseInput -> split name/args -> lookup -> run inside try/catch; unknown name prints `Unknown command: <name>`; a RuntimeException prints `Error: <message>` |
| `parseInput(input) -> String[]` | Trims; empty -> no parts. If it starts with `echo ` and contains a quote, takes the text between the first and next quote as content and the rest (minus a leading `>`) as the file: `["echo", content, file]`. Otherwise splits on a single space |
### ListingStrategy -- Strategy Pattern
```
Why Strategy?
  ls output format varies (plain names vs long listing). LsCommand picks a
  strategy from the flag; adding "ls -a" or JSON output = new class, no change
  to the other strategies.
ListingStrategy (interface)
|-- format(Map<String, FileSystemNode> children) -> String
Concrete:
|-- SimpleListing   -- String.join("  ", children.keySet())
+-- DetailedListing -- one line per child: "%-4s  %-6s  %s  %s"
      type = "DIR " or "FILE", size = "-" or "<n>B", createdAt date, name.
      Lines are joined with newlines and the result is trimmed.
```
### Command Pattern
```
Why Command?
  The Shell knows nothing about what a command does. It maps a name to a
  Command object and calls execute(fs, args). New command = new class +
  one commands.put(...) line. No switch statement to edit.
```
---
## 5. Interaction Flows
### Shell.execute("mkdir home/user")
```
1. parseInput("mkdir home/user") -> ["mkdir", "home/user"]
2. name = "mkdir", args = ["home/user"]
3. commands.get("mkdir") -> MkdirCommand
4. MkdirCommand.execute(fs, args):
   a. fs.resolveParentAndName("home/user"): lastSlash = 4
      parentPath = "home", childName = "user"
   b. resolvePath("home") from currentDirectory -> Directory home
   c. home.addChild(new Directory("user", home))
5. Any RuntimeException is caught by Shell and printed as "Error: <message>"
```
### resolvePath worked examples
```
Current directory = /home/user
resolvePath("/home")            -> start at root, child home
resolvePath("documents")        -> start at current, child documents
resolvePath("..")               -> parent of /home/user = /home
resolvePath("../user/./docs")   -> /home, user, skip ".", docs
resolvePath("..") at root       -> stays at root (parent is null)
resolvePath("readme.txt/x")     -> "Not a directory: readme.txt"
resolvePath("nope")             -> "Not found: nope"
```
### echo parsing
```
Input:  echo "Hello World! This is my file system." > readme.txt
parseInput -> firstQuote..nextQuote gives content, rest = "> readme.txt"
           -> strip ">" -> "readme.txt"
           -> ["echo", "Hello World! This is my file system.", "readme.txt"]
EchoCommand: resolvePath("readme.txt"); setContent(content).
The file must already exist (touch first); echo does not create files.
A quoted string with no closing quote falls through to split(" ").
```
### ls and ls -l
```
ls     -> SimpleListing:   "notes.txt  projects  documents  readme.txt"
ls -l  -> DetailedListing:
          FILE  15B     2026-11-26  notes.txt
          DIR   -       2026-11-26  projects
Entry order is the HashMap iteration order, not insertion order.
```
### Demo scenario in Main
```
mkdir home, home/user, home/user/documents, home/user/projects
cd home/user ; pwd                       -> /home/user
touch readme.txt, notes.txt
echo "..." > readme.txt ; echo "..." > notes.txt
ls ; ls -l ; cat readme.txt ; cat notes.txt
cd .. ; pwd                              -> /home
cd /home/user/documents ; pwd            -> /home/user/documents
Error cases (from /home/user/documents):
  cd nonexistent                         -> Error: Not found: nonexistent
  mkdir home                             -> succeeds silently (creates documents/home)
  cat documents                          -> Error: Not found: documents
  echo "text" > missing                  -> Error: Not found: missing
```
---
## 6. Concurrency
| Component | Mechanism | Why |
|---|---|---|
| `Directory.children` | plain `HashMap` | V2 is single-threaded (one Shell); V1's ConcurrentHashMap was dropped |
| `FileSystem.currentDirectory` | none | One shell session owns it |
| `Shell.commands` | HashMap, filled in constructor, read-only afterwards | Safe to read from many threads once built |
```
V2 is not thread-safe. To share one FileSystem across threads:
  - use ConcurrentHashMap (or a lock per Directory) for children,
  - keep currentDirectory per Shell/session instead of in FileSystem,
  - guard File.content with synchronized or volatile.
```
### Project Structure
```
10-InMemoryFileSystemV2/
|-- src/main/java/com/lld/inmemoryfilesystemv2/
|   |-- model/
|   |   |-- FileSystemNode.java   (abstract: name, parent, createdAt)
|   |   |-- Directory.java        (children map)
|   |   +-- File.java             (content, getSize)
|   |-- command/
|   |   |-- Command.java          (interface)
|   |   |-- MkdirCommand.java
|   |   |-- TouchCommand.java
|   |   |-- CdCommand.java
|   |   |-- PwdCommand.java
|   |   |-- LsCommand.java
|   |   |-- CatCommand.java
|   |   +-- EchoCommand.java
|   |-- strategy/
|   |   |-- ListingStrategy.java  (interface)
|   |   |-- SimpleListing.java
|   |   +-- DetailedListing.java
|   |-- shell/
|   |   +-- Shell.java            (parse + dispatch)
|   |-- FileSystem.java           (root, currentDirectory, path resolution)
|   +-- Main.java                 (scripted demo)
|-- pom.xml
+-- InMemoryFileSystemV2Design.md
```
