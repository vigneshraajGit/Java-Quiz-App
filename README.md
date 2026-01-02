Quiz Management System (Swing) - Manual Project Setup

Project Structure
-----------------
src/
  models/
  services/
  ui/
    Main.java
  utils/
data/
  users.txt
  classes.txt
  scores.txt
  quizzes/
    quiz_QZ101.txt
    questions_QZ101.txt
    quiz_QZ102.txt
    questions_QZ102.txt
  attempts/ 

Requirements
------------
- Java 8+ (no external libraries)
- compile with javac, run with java

=====================================
Teacher 
login : admin
password : admin-crt
=====================================

Compile
-------
From the project root (where this README.txt is located):

    javac -cp . -d out src/*.java src/models/*.java src/services/*.java src/ui/*.java

This compiles sources into the "out" directory, preserving packages.

Run
---
From the project root after successful compilation:
    java -cp out Main





