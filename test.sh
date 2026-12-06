#!/bin/bash
cd /workspaces/OOAD
javac -cp "out:sqlite-jdbc.jar" -d out IntegrationTest.java
mkdir -p /tmp/testrun && cd /tmp/testrun
java -cp "/workspaces/OOAD/out:/workspaces/OOAD/sqlite-jdbc.jar" IntegrationTest
