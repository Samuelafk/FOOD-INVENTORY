# MySQL setup

1. Open `database.sql` in MySQL Workbench and execute it. Refresh the **Schemas** panel; the `food_inventory` schema and its tables will appear.
2. In PowerShell, set the local MySQL account details for the current terminal:

   ```powershell
   $env:MYSQL_USER = "root"
   $env:MYSQL_PASSWORD = "MY_PASSWORD"
   ```

   Optionally set `MYSQL_URL` if MySQL is not listening at `localhost:3306`.
3. From the project folder, run `mvn exec:java`.

The application stores stocks and institutions in MySQL. Keep credentials in environment variables; do not put them in the source files.
