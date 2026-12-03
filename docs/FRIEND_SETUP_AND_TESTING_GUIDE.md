# MAFIOSO — Collaborator Setup, Git, Docker & Testing Guide (Beginner Friendly)

This guide is written for teammates who are **new to Git, Docker, and web development**. Follow the steps in order to fix Git/IDE connection issues, start the app with Docker, create all 3 user roles (`Student`, `Consultant`, `Admin`), understand database sharing, and pull updates smoothly.

---

## Part 1: Fixing Git & IDE Connection (`git status` / `git branch` Not Working)

### Why `git status` or `git branch` Fails
When you clone a GitHub repository, Git creates a hidden folder named `.git` inside the project folder. Git commands (`git status`, `git branch`, `git pull`) **only work when your terminal and IDE are opened inside that exact folder**.

Common reasons it fails on a new PC:
1. **Wrong folder open in the IDE or terminal:**
   - Example: You created `D:\Projects` and ran `git clone ...`. Git created `D:\Projects\MAFIOSO\`.
   - If you opened `D:\Projects` instead of `D:\Projects\MAFIOSO` (the folder that contains `compose.yaml`, `backend/`, `frontend/`, and the hidden `.git` folder), Git says:
     `fatal: not a git repository (or any of the parent directories): .git`
2. **Downloaded as a ZIP file instead of `git clone`:**
   - Clicking **Code -> Download ZIP** on GitHub does **not** include `.git`. Git commands will never work in a ZIP download.
3. **Git is not installed (or IDE was open before installing Git):**
   - Terminal says: `'git' is not recognized as the name of a cmdlet...`
   - Fix: Install [Git for Windows](https://git-scm.com/download/win) with default options, then **completely close and reopen your IDE**.
4. **GitHub Collaborator Invite Not Accepted / Not Logged In:**
   - Accepting the collaborator invite in your email (or at the repo's `/invitations` page) and signing in with GitHub when prompted lets `git pull` / `git push` access the repository.
5. **Windows "dubious ownership" error:**
   - If Git prints `fatal: detected dubious ownership in repository at 'D:/.../MAFIOSO'`, run:
     ```powershell
     git config --global --add safe.directory D:/path/to/MAFIOSO
     ```
     *(Replace `D:/path/to/MAFIOSO` with your actual folder path using `/` slashes.)*

### Clean Fix: Re-Clone Properly (Recommended If Unsure)
1. Open **Windows PowerShell** (not Git Bash for now).
2. Go to where you keep projects (for example `D:\`):
   ```powershell
   cd D:\
   git clone https://github.com/joydebnath2288/MAFIOSO.git
   cd MAFIOSO
   ```
3. Verify you are in the right folder—you should see `compose.yaml` and Git should respond cleanly:
   ```powershell
   dir compose.yaml
   git status
   git branch
   ```
4. In your IDE (VS Code / IntelliJ / etc.), click **File -> Open Folder...** and select **`D:\MAFIOSO`** (the folder that directly contains `compose.yaml`).

---

## Part 2: Understanding Tomcat & Why `AdminBootstrapCli` Failed

### Where Is Tomcat Installed?
**Apache Tomcat 9 is installed inside the `backend` Docker container**, **not** on your Windows `C:\` or `D:\` drive.
You do **not** need to install Tomcat or Java on your PC, and you do **not** need to search Windows for Tomcat.

Inside the running `backend` container, the real path is indeed:
- `/usr/local/tomcat/webapps/ROOT/WEB-INF/classes`
- `/usr/local/tomcat/webapps/ROOT/WEB-INF/lib/*`

If you ever want to confirm Tomcat is inside the container, run this in **PowerShell** from the project folder:
```powershell
docker compose exec backend ls -la /usr/local/tomcat/webapps/ROOT/WEB-INF
```

### Why `docker compose exec -it backend java -cp ... AdminBootstrapCli` Showed an Error
There are 4 common causes on Windows:

1. **Using Git Bash instead of PowerShell (Most Common):**
   - Git Bash automatically rewrites Linux paths starting with `/` (like `/usr/local/tomcat/...`) into Windows paths (`C:/Program Files/Git/usr/local/tomcat/...`). Inside the Linux Docker container that path does not exist, causing `Error: Could not find or load main class com.mafioso.bootstrap.AdminBootstrapCli`.
   - Git Bash can also fail on `-it` with `the input device is not a TTY`.
   - **Fix:** Always run `docker compose` commands in **Windows PowerShell** (or prefix with `MSYS_NO_PATHCONV=1 winpty` if using Git Bash).
2. **Not in the `MAFIOSO` root folder (where `compose.yaml` lives):**
   - Error: `no configuration file provided: not found`.
   - **Fix:** `cd` into the folder containing `compose.yaml` first.
3. **The `backend` container is not running yet:**
   - Error: `service "backend" is not running` (or Docker Desktop is closed).
   - **Fix:** Open **Docker Desktop**, wait until it says **Engine running**, run `docker compose up --build -d`, and wait until `docker compose ps` shows `(healthy)`.
4. **An Admin account already exists in the database:**
   - Error: `[MAFIOSO Bootstrap] Refused: An initial ADMIN account already exists.`
   - This is normal if an Admin was already created (or if you imported a database backup that already had an Admin). You only run `AdminBootstrapCli` once per fresh database.

---

## Part 3: Starting the Project with Docker (First-Time Setup)

Open **PowerShell** inside the `MAFIOSO` folder (where `compose.yaml` is):

1. **Create `.env` from the template** (`.env` is ignored by Git so every PC makes its own):
   ```powershell
   Copy-Item .env.example .env
   ```
2. Open `.env` in your editor/Notepad and replace the two placeholder passwords:
   ```dotenv
   DB_PASSWORD=StrongDbPassword123
   DB_ROOT_PASSWORD=StrongRootPassword123
   ```
   *(Keep `DB_HOST=db` and `DB_PORT=3306` unchanged!)*
   - **Port 80 busy?** If Docker says port `80` is already allocated, change `APP_HTTP_PORT=80` to `APP_HTTP_PORT=8088` and open `http://localhost:8088` instead of `http://localhost`.
3. **Build and start all 3 containers** (Database, Java Backend, React Frontend):
   ```powershell
   docker compose up --build -d
   ```
   *(First build takes 2–5 minutes.)*
4. **Confirm all 3 containers are healthy:**
   ```powershell
   docker compose ps
   ```
   Wait until `mafioso-db-1`, `mafioso-backend-1`, and `mafioso-frontend-1` all say `Up` and `(healthy)`.
5. Open your browser to **`http://localhost`**.

---

## Part 4: Creating All 3 User Accounts for Testing

MAFIOSO has 3 roles: **Student (Client)**, **Consultant**, and **Admin**.

> **Password Rule for All Accounts:**
> Must be **8–72 characters** and include at least:
> - 1 uppercase letter (`A–Z`)
> - 1 lowercase letter (`a–z`)
> - 1 number (`0–9`)
> - 1 special character (e.g. `@`, `#`, `!`, `$`)
> Example test password: `TestUser@123`

### 1. Create a Student (Client) Account (Browser)
1. Go to **`http://localhost/register`**.
2. Fill in Full Name, Email, and a strong Password.
3. Submit and sign in at **`http://localhost/login`**.

### 2. Create the Admin Account (PowerShell — One Time Only)
Run in **Windows PowerShell** inside the `MAFIOSO` folder:
```powershell
docker compose exec -it backend java -cp "/usr/local/tomcat/webapps/ROOT/WEB-INF/classes:/usr/local/tomcat/webapps/ROOT/WEB-INF/lib/*" com.mafioso.bootstrap.AdminBootstrapCli
```
Type the Admin **Full Name**, **Email**, and **Password** (note: when typing the hidden password, nothing appears on screen—that is normal security behavior; just type it and press Enter).

Sign in at **`http://localhost/login`** with that Admin email and password.

*(If you must use Git Bash instead of PowerShell, run:)*
```bash
MSYS_NO_PATHCONV=1 winpty docker compose exec -it backend java -cp "/usr/local/tomcat/webapps/ROOT/WEB-INF/classes:/usr/local/tomcat/webapps/ROOT/WEB-INF/lib/*" com.mafioso.bootstrap.AdminBootstrapCli
```

### 3. Create a Consultant Account (2 Options)

**Option A — Easiest Way: Inside the Admin Web UI (No Terminal Needed)**
1. Sign in as **Admin** at **`http://localhost/login`**.
2. Go to **`http://localhost/staff/consultants`**.
3. Click the button to create a new Consultant, fill in Name, Email, and Password, and save.

**Option B — Terminal CLI Way (PowerShell)**
```powershell
docker compose exec -it backend java -cp "/usr/local/tomcat/webapps/ROOT/WEB-INF/classes:/usr/local/tomcat/webapps/ROOT/WEB-INF/lib/*" com.mafioso.bootstrap.ConsultantProvisionCli
```

### Pro Tip: Testing All 3 Roles at the Same Time
Instead of logging out and back in constantly:
- **Chrome Normal Window:** Log in as **Student**
- **Chrome Incognito Window** (`Ctrl + Shift + N`): Log in as **Consultant**
- **Microsoft Edge (or a second Chrome Profile):** Log in as **Admin**

This lets you test sending messages, submitting applications, reviewing documents, and assigning consultants live across all 3 accounts simultaneously.

---

## Part 5: Sharing the Database Between Two PCs

By default, Docker creates a **separate private MySQL database inside each PC** (`mafioso_mysql_data`). There are two ways to share data:

### Option A: Share a Database Snapshot (Recommended for Testing)
You export your database as a `.sql` file and send it to your friend (via WhatsApp/Discord/Drive—do **not** commit it to Git):

1. **On the sender's PC (export backup):**
   ```powershell
   docker compose exec -T db sh -c 'mysqldump -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" "$MYSQL_DATABASE"' > mafioso_backup.sql
   ```
2. Send `mafioso_backup.sql` to your friend and place it in his `MAFIOSO` folder.
3. **On the receiver's PC (make sure Docker is running, then import):**
   ```powershell
   Get-Content mafioso_backup.sql -Raw | docker compose exec -T db sh -c 'mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" "$MYSQL_DATABASE"'
   ```
4. **Important:** After importing, your friend now has **your exact users** (including your Admin, Consultant, and Student accounts), so he should log in using the credentials you created—and `AdminBootstrapCli` is no longer needed because an Admin already exists in that database. *(Note: uploaded document files on disk are stored in a separate Docker volume and are not inside the `.sql` dump.)*

### Option B: Live Shared Remote Database (Not Recommended for Local Dev)
In `compose.yaml`, MySQL is intentionally isolated inside Docker so strangers cannot connect to it. Sharing one live MySQL database across two different PCs requires hosting MySQL on a public cloud server (or tunneling port `3306` over Tailscale/VPN) and changing `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, and `DB_PASSWORD` in both `.env` files. Even then, uploaded files in `/var/mafioso/storage/documents` live on each PC separately, so files uploaded by one PC won't exist on the other PC's disk. For QA testing, **Option A** (or creating the 3 accounts locally on each PC) is much simpler and more reliable.

---

## Part 6: Daily Cheat Sheet (`git pull` & `docker compose`)

### 1. Getting Latest Changes from GitHub (`git pull`)
Whenever the developer pushes new code, open **PowerShell** inside `MAFIOSO` and run:
```powershell
git checkout LEGIT
git pull origin LEGIT
```
*(Because you are testing and not editing code, your `git status` should stay clean. If you accidentally changed a file and `git pull` complains, you can discard local edits with `git restore .` before pulling—only run that if you didn't intend to keep local code changes!)*

After pulling new code, **rebuild and restart Docker** so the new Java/React changes take effect:
```powershell
docker compose up --build -d
```

### 2. Everyday `docker compose` Commands
Always run these from inside the `MAFIOSO` folder while Docker Desktop is running:

| What you want to do | Command |
| --- | --- |
| Start the app (no code changes) | `docker compose up -d` |
| Rebuild & start after `git pull` | `docker compose up --build -d` |
| Check if all 3 services are healthy | `docker compose ps` |
| View backend logs (if something errors) | `docker compose logs -f backend` |
| Turn the app OFF safely (**keeps database & accounts**) | `docker compose down` |

> **WARNING — NEVER run `docker compose down -v`**
> Adding `-v` deletes the database volume and **permanently erases all test accounts, applications, and uploaded files**. Always use `docker compose down` without `-v`.

---

## Part 7: Remote Control & Live Troubleshooting (Helping From Another Country)

If your teammate is stuck on errors and you need to inspect or control his PC remotely (for example, Bangladesh ↔ UK):

### Recommended Free Remote Desktop Tools
1. **RustDesk** (Free, open-source, no session limits) — Both install RustDesk; your friend shares his **ID** and **one-time password**, and you get full mouse/keyboard control.
2. **Windows Quick Assist** (Built into Windows 10/11 — press `Win + Ctrl + Q`, no install needed) — You click **Help someone**, share the **6-digit code**, and request control.
3. **Chrome Remote Desktop** (`remotedesktop.google.com/support`) — Works in Chrome with a one-time **12-digit support code**.
4. **AnyDesk** — Lightweight (~5 MB); your friend shares his AnyDesk address and clicks **Accept**.

*(Security tip: Always use one-time session codes/passwords and close the remote app once finished.)*

### 2-Minute Diagnostic Checklist Once Connected to His PC
Run these in **PowerShell** inside his `MAFIOSO` folder to spot the exact root cause immediately:
```powershell
# 1. Verify you are in the project root (must show compose.yaml and .git)
dir compose.yaml, .env
git --version
git status
git branch -a

# 2. Verify Docker containers are actually running and healthy
docker compose ps

# 3. If backend is unhealthy or failing, read the exact Java/DB error
docker compose logs backend --tail 60
```
Common things to inspect visually on his PC:
- Make sure `.env` is named `.env` (not `.env.txt`) and keeps `DB_HOST=db` and `DB_PORT=3306`.
- Make sure the IDE opened the folder directly containing `.git` and `compose.yaml` (not a parent folder).
- Make sure quotes in the `docker compose exec` command are straight `"` quotes (not smart/curly `“` `”` quotes from chat apps).
