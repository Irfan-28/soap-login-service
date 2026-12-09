# SOAP Login Service

A minimal SOAP service with one operation, `Login`, built with Spring Boot 3.5.5, Spring-WS, and Java 21.

## Endpoints

| Item | URL |
|---|---|
| SOAP endpoint (POST) | `http://localhost:9090/ws/login` |
| WSDL (GET) | `http://localhost:9090/ws/login.wsdl` |

Target namespace: `http://login.example.com/wsdl`. Port type `LoginPort`, `document/literal`, SOAP 1.1.

## Operation

**`Login`** takes `email` and `password`, and returns `success` (boolean) and `message` (string).

| Case | `success` | `message` |
|---|---|---|
| Valid credentials | `true` | `Login successful` |
| Wrong password or unknown email | `false` | `Invalid email or password` |
| Blank `email` or `password` | `false` | `Invalid email or password` |
| Missing `<email>` or `<password>` element | SOAP fault (Client) | — |
| Malformed XML | HTTP `400`, empty body | — |

Failed logins return HTTP 200 with `success=false`. Emails match case-insensitively.

## Credentials

`backend/credentials.txt`, one `email:password` per line:

```
# Lines starting with # and blank lines are ignored.
admin@example.com:admin@123
john.doe@example.com:john@123
jane@example.com:jane@123
```

- The first colon separates email from password, so passwords may contain `:`.
- The file may be UTF-8 (with or without a BOM) or UTF-16 (what Notepad's "Unicode" option saves).
- The file is re-read on every `Login`, so edits apply without a restart.

## Run

Requires JDK 21 and Maven. Run from the `backend` folder:

```powershell
cd backend
mvn spring-boot:run
```

Use `mvn spring-boot:run`, not `java -jar`. On this machine `java.exe` on `PATH` is a broken shim, and Maven uses `JAVA_HOME` correctly.

Run the tests with:

```powershell
mvn -B test
```

## Test with SoapUI

Start the service first (see **Run**), then:

1. Open SoapUI and choose **File → New SOAP Project**.
2. Project Name: `SOAP Login Service`.
3. Initial WSDL: `http://localhost:9090/ws/login.wsdl`. Leave the other options as they are and click **OK**.

SoapUI creates `SOAP Login Service → LoginBinding → Login → Request 1`. The endpoint `http://localhost:9090/ws/login` is read from the WSDL.

**Send a valid login**

1. Double-click **Request 1**. It shows placeholders for the two fields:
   ```xml
   <email>?</email>
   <password>?</password>
   ```
2. Replace the `?` values:
   ```xml
   <email>admin@example.com</email>
   <password>admin@123</password>
   ```
3. Click the green **▶** button.

Expected response: `success` is `true` and `message` is `Login successful`.

**Other cases to try**

| Change the request to | Expected |
|---|---|
| `admin@example.com` / `wrong` | `success` `false`, `Invalid email or password` |
| `ADMIN@example.com` / `admin@123` | `success` `true` (email is case-insensitive) |
| Empty `<email></email>` and `<password></password>` | `success` `false` |
| Delete the `<password>` element | SOAP fault, `Client`, "Login requires both…" |

**Live credential reload (optional):** add `tester@example.com:test123` to `backend/credentials.txt` while the service runs, then log in as that user. It should succeed without a restart. Remove the line afterwards.

**If SoapUI shows the wrong fields** (for example `success` and `message` in the request), re-import the WSDL: delete the project or choose **Reimport WSDL**. SoapUI caches the old definition.

## Troubleshooting

| Symptom | Check |
|---|---|
| Every login returns `success=false`, even for seeded accounts | Startup log line `Credentials file:` must show `…\backend\credentials.txt`. If it says `NOT FOUND`, the service was started from the wrong folder. Run it from `backend`. |
| Log says `Cannot read credentials file` | The file is locked or unreadable. Close other programs that have it open. |
| Edits to `credentials.txt` have no effect | Save the file, then retry. No restart is needed, but the file must be saved to disk. |
| Port 9090 already in use | Stop the other process using port 9090. The port is fixed. |
| SoapUI cannot load the WSDL | Confirm `http://localhost:9090/ws/login.wsdl` opens in a browser while the service runs. |

## Example request and response

Request (`login-request.xml`):

```xml
<?xml version="1.0" encoding="UTF-8"?>
<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
  <soap:Header/>
  <soap:Body>
    <Login xmlns="http://login.example.com/wsdl">
      <email>admin@example.com</email>
      <password>admin@123</password>
    </Login>
  </soap:Body>
</soap:Envelope>
```

Send it:

```powershell
$body = Get-Content .\login-request.xml -Raw
Invoke-WebRequest -Uri "http://localhost:9090/ws/login" `
  -Method Post `
  -ContentType "text/xml; charset=utf-8" `
  -Headers @{ SOAPAction = "" } `
  -Body $body
```

Response:

```xml
<SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/">
  <SOAP-ENV:Header/>
  <SOAP-ENV:Body>
    <ns2:LoginResponse xmlns:ns2="http://login.example.com/wsdl">
      <ns2:success>true</ns2:success>
      <ns2:message>Login successful</ns2:message>
    </ns2:LoginResponse>
  </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
```

## Project layout

```
SOAP Project/
├── README.md
└── backend/
    ├── pom.xml
    ├── credentials.txt
    └── src/
        ├── main/
        │   ├── resources/
        │   │   ├── application.properties
        │   │   └── wsdl/
        │   │       ├── login.wsdl          # published contract (hand-written)
        │   │       └── login.xsd           # schema; JAXB classes generated from it
        │   └── java/com/example/soap/
        │       ├── SoapLoginApplication.java
        │       ├── config/WebServiceConfig.java    # /ws/* servlet, publishes login.wsdl
        │       ├── endpoint/LoginEndpoint.java
        │       ├── endpoint/MalformedRequestException.java
        │       └── service/CredentialStore.java
        └── test/java/com/example/soap/
            ├── LoginEndpointTest.java          # end-to-end over HTTP
            └── service/CredentialStoreParseTest.java
```

## Security notes

- Passwords are stored in plain text in `credentials.txt`. This is a local test service, not a production authentication system.
- Passwords are never logged.
- There is no rate limiting or account lockout.
- There is no transport encryption (plain HTTP) and no WS-Security.
