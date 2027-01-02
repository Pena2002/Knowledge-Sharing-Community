#!/bin/sh
exec java -Xmx220m -Xss512k -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -XX:ActiveProcessorCount=1 -XX:ReservedCodeCacheSize=32m -jar app.jar --spring.profiles.active=render
