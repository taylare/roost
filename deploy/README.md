# Deploying Roost

These steps assume Ubuntu with Java 21, Maven, Apache and certbot already installed,
and the repository cloned to `/srv/roost`. Run them on the server as root.

1. Add a DNS `A` record for `roost.taylarechichi.com` pointing at the server.

2. Check that port 8081 is free. This should print nothing.

   ```bash
   ss -ltnp | grep ':8081 '
   ```

3. Build the app.

   ```bash
   cd /srv/roost && mvn -q -DskipTests package
   ```

4. Start it as a service.

   ```bash
   cp deploy/roost.service /etc/systemd/system/
   systemctl daemon-reload
   systemctl enable --now roost
   sleep 15 && curl -s http://127.0.0.1:8081/actuator/health
   ```

5. Put Apache in front of it and add HTTPS.

   ```bash
   cp deploy/apache-roost.conf /etc/apache2/sites-available/roost.conf
   a2enmod proxy proxy_http
   a2ensite roost
   apache2ctl configtest && systemctl reload apache2
   certbot --apache -d roost.taylarechichi.com
   ```

## Updating

```bash
cd /srv/roost && git pull && mvn -q -DskipTests package && systemctl restart roost
```
