# Knowledge-Sharing-Community
干货铺 | 知识分享社区

## Run locally

Use Java 17 and Maven 3.9. Run `mvn test` against isolated H2, then `mvn package`.
Create a UTF-8 MySQL database named `knowledge_sharing`. Set MYSQLUSER and MYSQLPASSWORD in the IDE environment. Use a dedicated account with CREATE, REFERENCES, SELECT and INSERT on this database. Run `java -jar target/knowledge-community-1.0.0.jar` and open http://localhost:8080.
The schema initializer creates missing tables and Hibernate validates existing tables. Back up legacy databases before any changes.

## Render Free and Aiven PostgreSQL

Create a free PostgreSQL service on Aiven. Use the Docker web service in render.yaml with the Free instance type. Enter PGHOST, PGPORT, PGUSER and PGPASSWORD privately in Render. PGDATABASE defaults to defaultdb. Upload the Aiven CA certificate as a Render secret file named ca.pem before starting the service. The render profile verifies the host and certificate and uses RENDER_EXTERNAL_URL for public metadata. Check /robots.txt and /sitemap.xml after deployment. The database persists outside the web container. Existing MySQL records require a separate migration.

## Backups

Rotate any previously exposed credentials. Configure a local MySQL login path with `mysql_config_editor set --login-path=community --host=localhost --user=root --password`. Run `./backup.ps1` in PowerShell. Keep dumps private and encrypted. Restore into a separate empty database and compare counts and article ownership before migration. Verify PostgreSQL backup retention separately on Aiven.

## Small Docker instances

The container exposes port 8080 and uses JVM settings tested locally with a 100 MiB Java heap. For a host without secret files, set PG_CA_BASE64 to the base64 encoding of the full Aiven CA PEM, set PUBLIC_URL to the HTTPS origin and use the same render profile and PG variables above. Do not put database credentials in the upload. Back4App file uploads require manual redeployment. Its free URL has a 60-minute lifetime according to the dashboard.
