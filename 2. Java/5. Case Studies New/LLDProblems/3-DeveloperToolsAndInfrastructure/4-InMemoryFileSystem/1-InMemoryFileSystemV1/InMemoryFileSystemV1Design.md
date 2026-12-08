# In-Memory File System V1 -- LLD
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
V1 is the "start here in the interview" version: a tree of nodes plus a
FileSystem facade that creates directories and files from absolute paths.
A FileSystem owns a root Directory named "/" whose parent is null.
A Node is the common base of Directory and File:
  name, parent Directory, createdAt timestamp, isDirectory().
  (Composite pattern: a Directory holds Nodes, and a Node can be a Directory.)
A Directory holds its children in a Map<name, Node>.
  Child names are unique inside one directory (addChild fails if the name exists).
A File holds a String content (empty on creation) and reports its size
  as content.length().
FileSystem operations (all take ABSOLUTE paths such as /home/users/abc):
  makeDirectory(path) -> create a Directory under the parent path
  touch(path)         -> create an empty File under the parent path
  cat(path)           -> return the content of a File
Path handling is manual string work:
  getParentPath("/home/users/abc") = "/home/users"
  getChildName("/home/users/abc")  = "abc"
  A path with its only slash at index 0 ("/home") has parent "/" (root).
  navigateToDirectory(path) splits on "/" and walks down from root.
V1 has NO shell, NO commands, NO current directory, NO relative paths,
  NO ".." and NO ls. Main is an empty stub (no demo scenario).
Thread-safety: a Directory stores children in a ConcurrentHashMap and uses
  putIfAbsent, so two threads creating the same name cannot both succeed.
```
---
## 2. Requirements
### Functional
1. Create a directory at an absolute path (parent must exist)
2. Create an empty file at an absolute path (parent must exist)
3. Read the content of a file by absolute path
4. Names are unique within a directory (duplicate -> error)
5. A file has content and a size; every node records its creation time
6. Navigating through a missing component fails with "<name> not found"
### Non-Functional
1. OOP with clear separation: model (Node/Directory/File) vs FileSystem facade
2. Thread-safe child insertion (atomic putIfAbsent)
3. Easy to extend: V2 adds commands, relative paths and listing on top of this model
---
## 3. Core Entities (Top-Down)
```
FileSystem (facade -- makeDirectory, touch, cat, path parsing)
  +-- root : Directory ("/", parent = null)
        +-- Node (abstract: name, parent, createdAt, isDirectory())   <-- Composite Pattern
              |-- Directory (children : ConcurrentHashMap<String, Node>)
              +-- File      (content : String, getSize())
```
---
## 4. Entity Details
### Node (abstract)
| Field/Method | Description |
|---|---|
| `final String name` | Node name (unique inside its parent) |
| `Directory parent` | Parent directory (null for root); re-set by `addChild` |
| `final LocalDateTime createdAt` | Set to `now()` in the constructor |
| `getName()`, `getParent()`, `setParent(parent)`, `getCreatedAt()` | Accessors |
| `isDirectory() -> boolean` | Abstract; true for Directory, false for File |
### Directory (extends Node)
| Field/Method | Description |
|---|---|
| `Map<String, Node> children` | `ConcurrentHashMap` keyed by child name |
| `addChild(node)` | Sets `node.parent = this`, then `putIfAbsent`; throws `Already Exists: <name>` if present |
| `getChild(name) -> Node` | Child or null |
| `hasChild(name) -> boolean` | True if a child with that name exists |
| `getChildren() -> Map<String, Node>` | The live children map |
| `isDirectory() -> boolean` | true |
### File (extends Node)
| Field/Method | Description |
|---|---|
| `String content` | Starts as `""` |
| `getContent()`, `setContent(content)` | Read / replace content |
| `getSize() -> int` | `content.length()` |
| `isDirectory() -> boolean` | false |
### FileSystem
| Field/Method | Description |
|---|---|
| `final Directory root` | Root directory `"/"`, parent null |
| `makeDirectory(path)` | Parent path + name -> navigate to parent -> `parent.addChild(new Directory(name, parent))` |
| `touch(path)` | Same as above but adds `new File(name, parent)` |
| `cat(path) -> String` | Navigates to the node; throws `Not a file path` if it is a directory; else returns the file content |
| `getParentPath(path)` | Substring before the last `/`; `"/"` if the last `/` is at index 0 |
| `getChildName(path)` | Substring after the last `/` |
| `navigateToDirectory(path)` | `"/"` -> root; else walk each non-empty segment from root; `"<segment> not found"` if missing |
```
Why Composite?
  Directory and File are both Nodes, so a Directory can hold either without
  type checks at insertion time. Tree traversal treats them uniformly.
Why a FileSystem facade?
  Callers deal with path strings only. Path splitting and navigation live in
  one place, and the model classes stay free of path logic.
```
---
## 5. Interaction Flows
### makeDirectory("/home/users/abc")
```
1. parentPath = getParentPath(path)  -> "/home/users"
   name       = getChildName(path)   -> "abc"
2. parent = navigateToDirectory("/home/users")
   -- start at root, split on "/", skip empty segments
   -- for each segment: current = current.getChild(segment)
   -- missing segment -> RuntimeException("<segment> not found")
3. newDirectory = new Directory("abc", parent)
4. parent.addChild(newDirectory)
   -- putIfAbsent; existing name -> RuntimeException("Already Exists: abc")
```
### touch("/home/users/notes.txt")
```
Same steps as makeDirectory, except step 3 creates new File("notes.txt", parent).
```
### cat("/home/users/notes.txt")
```
1. node = navigateToDirectory(path)
2. if node.isDirectory() -> RuntimeException("Not a file path")
3. return ((File) node).getContent()
```
### Edge cases
```
Root child:  makeDirectory("/home")
  lastIndex == 0 -> parentPath = "/", name = "home" -> parent is root.
Missing parent: makeDirectory("/a/b") with no /a -> "a not found".
Duplicate:   makeDirectory("/home") twice -> "Already Exists: home".
Relative path (e.g. "docs"): no "/" -> lastIndexOf = -1 -> not supported in V1.
```
---
## 6. Concurrency
| Component | Mechanism | Why |
|---|---|---|
| `Directory.children` | ConcurrentHashMap | Safe concurrent reads and writes of the child map |
| `Directory.addChild` | `putIfAbsent` | Atomic "create if absent"; exactly one thread wins for a given name |
```
What is NOT protected:
  Multi-step operations (navigate, then add) are not atomic as a whole.
  File.content is a plain field with no synchronization.
  Fine for an interview-scope V1; V2 and later keep the same model.
```
### Project Structure
```
9-InMemoryFileSystemV1/
|-- src/main/java/com/lld/inmemoryfilesystemv1/
|   |-- model/
|   |   |-- Node.java            (abstract: name, parent, createdAt, isDirectory)
|   |   |-- Directory.java       (children map, addChild/getChild/hasChild)
|   |   +-- File.java            (content, getSize)
|   |-- FileSystem.java          (makeDirectory, touch, cat, path parsing)
|   +-- Main.java                (empty stub)
|-- pom.xml
+-- InMemoryFileSystemV1Design.md
```
