# Google login

The backend accepts a Google ID token and exchanges it for the same access and refresh tokens that the password login returns. After that, every API works exactly as before with `Authorization: Bearer <accessToken>`.

## Setup

1. In Google Cloud Console create an OAuth client of type "Web application". Add every frontend origin (for example `http://localhost:5173`) under "Authorized JavaScript origins".
2. Put the client ID in `backend/.env` as `GOOGLE_CLIENT_ID`. It is not a secret, but it stays out of Git like the other settings. Without it, Google login answers 401 for everyone.
3. Create the user first. Google login never creates accounts: the Google email must already exist in the system. Emails are matched in lower case.

## Endpoint

`POST /api/auth/google`

Request body:

```json
{ "idToken": "<the credential returned by Google>" }
```

| Status | Meaning |
|---|---|
| 200 | Same body as `/api/auth/login`: `accessToken`, `refreshToken`, `tokenType`, `expiresInSeconds` |
| 400 | `idToken` is blank |
| 401 | Token is invalid, expired, issued for another application, the Google email is not verified, there is no account for that email, or the account is disabled |

## Frontend (React)

Load `https://accounts.google.com/gsi/client`, then:

```js
google.accounts.id.initialize({
  client_id: import.meta.env.VITE_GOOGLE_CLIENT_ID,
  callback: async (response) => {
    const res = await fetch(`${API_URL}/api/auth/google`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ idToken: response.credential }),
    });
    const tokens = await res.json();
  },
});
google.accounts.id.renderButton(document.getElementById("google-button"), {
  theme: "outline",
  size: "large",
});
```

`response.credential` is the ID token. Store the returned tokens the same way as after a password login. Refreshing works through `/api/auth/refresh` as before.
