# Knowledge-Sharing-Community
干货铺 | 知识分享社区

## Run locally

Use Java 17 and Maven 3.9. Run `mvn test` against isolated H2, then `mvn package`.
Create a UTF-8 MySQL database named `knowledge_sharing`. Set MYSQLUSER and MYSQLPASSWORD in the IDE environment. Use a dedicated account with CREATE, REFERENCES, SELECT and INSERT on this database. Run `java -jar target/knowledge-community-1.0.0.jar` and open http://localhost:8080.
The schema initializer creates missing tables and Hibernate validates existing tables. Back up legacy databases before any changes.

## Railway Free

Connect this repository and a MySQL service with a persistent volume in the same project. Reference MYSQLHOST, MYSQLPORT, MYSQLUSER, MYSQLPASSWORD and MYSQLDATABASE from the database service in the web service. Use the private network. Set PUBLIC_URL to the generated HTTPS origin. The Docker image enables secure cookies and the application reads PORT. Verify /robots.txt and /sitemap.xml before submitting the sitemap to Search Console. Check current free limits at https://docs.railway.com/pricing before provisioning.

## Backups

Rotate any previously exposed credentials. Configure a local MySQL login path with `mysql_config_editor set --login-path=community --host=localhost --user=root --password`. Run `./backup.ps1` in PowerShell. Keep dumps private and encrypted. Restore into a separate empty database and compare counts and article ownership before migration. Configure volume backups separately on the deployed service.
