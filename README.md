# QEasy
Software development project


---

# Register, Join Queue, QR joining, walk-ins and the unified queue (Avigya)

Branch: `avigya`. Stack: Kotlin, Jetpack Compose, Material 3, Firebase Authentication (email/password) and Cloud Firestore.
How the code works (for explaining it): [`docs/HOW_IT_WORKS.md`](docs/HOW_IT_WORKS.md).

## 1. Firebase setup (once per team)

1. Firebase console -> create a project (or use the team's).
2. **Authentication -> Sign-in method -> enable Email/Password.**
3. **Firestore Database -> Create database** (production mode).
4. **Firestore -> Rules** -> paste the contents of `firestore.rules` -> **Publish**.
5. **Project settings -> Add Android app** with package name `com.example.qeasy`.
   Download `google-services.json` and put it in `app/google-services.json`.
   It is git-ignored. **Never commit it.** Each teammate downloads their own copy from the same project.
6. Open the project in Android Studio and run on a phone/emulator with Google Play services.

### Seed data (Firestore console, "Start collection")

Collection `services`, any document id (this id is what the QR contains), fields:

| field | type | example |
|---|---|---|
| name | string | City Clinic |
| address | string | Main Road, Kathmandu |
| open | boolean | true |
| avgServiceMinutes (optional) | number | 5 |

Make a staff account: sign up in the app, then in Firestore open `users/<uid>` and change `role` from `customer` to `staff`
(the rules stop people from doing this themselves).

## 2. Data layout (shared contract, please don't rename)

```
users/{uid}                                  name, email, role (customer|staff|admin)
services/{sid}                               name, address, open
services/{sid}/days/{yyyy-MM-dd}             lastNumber
services/{sid}/days/{date}/tokens/{uid | walkin-N}
                                             uid (null for walk-ins), number, channel (REMOTE|QR|PHYSICAL),
                                             status (WAITING|CALLED|SERVED|SKIPPED), priority, createdAt
```
Queue order: `priority` descending, then `number` ascending. All entry methods share one number sequence per service per day.
"Day" uses the Asia/Kathmandu time zone on every device.

## 3. How to test

Unit tests (numbering, ordering, QR parsing, validation): `./gradlew testDebugUnitTest`

**Sign-up.** Open the app -> Create account. Try: empty fields, `abc` as email, a 5-character password (each shows an error under its field);
a valid account (then check Authentication shows the user and `users/<uid>` has name, email, role=customer);
the same email again ("already exists"); airplane mode ("No internet connection").

**Remote join.** Explore queues -> tap a service -> Join queue remotely -> Join queue. You see the blue token card (A-001).

**QR join.** Make a QR code containing `qeasy://join?code=<serviceId>` with any QR generator and show it on a screen.
In the app tap Scan QR -> scan it. Alternatives: scan it with the phone's normal camera (opens the app through the deep link),
or Scan QR -> "Enter location code instead" and type the service id.
Check the error cases: a QR with other text ("isn't a QEasy queue code"), a made-up id ("couldn't find that service"),
a service with `open = false` ("closed"), and scanning while logged out (you are sent to Create account, and
after sign-up the join continues by itself).

**Walk-ins.** Log in as a `staff` user -> Explore queues -> Add walk-in -> pick a service -> Create walk-in token.
It gets the next number from the same sequence (document id `walkin-N`, `uid` null, `channel` PHYSICAL).
A normal customer does not see the button and Firestore rejects the write.

**Duplicate joins.** Join the same service twice (or once remotely and once by QR) with one account:
you get the same token and `lastNumber` does not move. Tap "Join" quickly many times: still one token.

**Simultaneous joins.** Join the same service from two phones at the same moment (or sign up several accounts and tap together).
Numbers must be unique and sequential (1, 2, 3...). The unit test `manySimultaneousJoinsGetUniqueSequentialNumbers` simulates 48 at once.

## 4. Known limits

- A user gets one token per service per day (even after being served). A new day starts at 1 again.
- The "login" screen belongs to a teammate; `Routes.LOGIN` is a placeholder.
- Walk-in tokens can only be issued while the service is open.
