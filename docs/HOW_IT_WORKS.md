# How my part works (to explain to the instructor)

## The idea in one paragraph
Everyone who enters a queue (by app, by scanning the QR, or as a walk-in added by staff) gets a token from **one counter** per
service per day. The counter is the number `lastNumber` in `services/{sid}/days/{date}`. Giving out a token means:
"read lastNumber, add 1, save the new lastNumber and the token". That must happen **atomically**, otherwise two people
joining at the same moment would both get number 8. Firestore **transactions** make it atomic.

## Folder map
| Folder / file | What it does |
|---|---|
| `auth/SignUpValidator.kt` | Checks name, email, password before anything goes to Firebase (pure Kotlin, unit tested) |
| `auth/FirebaseAuthRepository.kt` | Creates the Firebase Auth user, saves `users/{uid}`; if saving fails it deletes the new user again |
| `auth/AuthErrorMapper.kt` | Turns Firebase errors into plain messages ("email already exists", "no internet"...) |
| `auth/ui/Register*.kt` | The Create account screen and its ViewModel |
| `queue/model/` | Plain data classes: Service, QueueToken, Channel, TokenStatus |
| `queue/domain/JoinQueue.kt` | **The core.** Rules for joining: closed service, duplicate join, next number, walk-in |
| `queue/domain/QueueTransaction.kt` | A small interface: "the reads/writes I need inside one transaction" |
| `queue/data/FirestoreTransactionRunner.kt` | Implements that interface with a real Firestore transaction (+ retries when busy) |
| `queue/data/FirestoreQueueRepository.kt` | Live listeners for services and tokens |
| `queue/domain/QueueOrdering.kt` | Order = priority first, then number. Computes people ahead and ETA |
| `queue/domain/QrLink.kt` | Builds and checks `qeasy://join?code=<serviceId>` |
| `queue/ui/` | Screens: services list, details (+ confirm dialog), QR scan, join-by-code, confirmation, staff walk-in |
| `app/QEasyApp.kt`, `MainActivity.kt` | Navigation and the deep link for QR links |
| `firestore.rules` | Who may read/write what |

## Why the layers
Screen (Compose) -> ViewModel (holds screen state) -> `JoinQueue` (rules) -> Firestore adapter (database).
`JoinQueue` does not know about Firebase, so I could unit test it with a fake database that behaves like Firestore transactions.

## The join, step by step (`JoinQueue.joinAsUser`)
1. Must be signed in; the service id must look valid.
2. Start a transaction. **Reads first:** the service, my token for today (id = my uid), `lastNumber`.
3. If I already have a token -> return it (this is why joining twice gives the same token).
4. If the service is closed -> error. Otherwise `number = lastNumber + 1`.
5. **Writes:** `lastNumber = number` and the token document.
6. If someone else changed `lastNumber` in the meantime, Firestore throws the attempt away and runs the steps again with the new value.

Walk-in (`addWalkIn`) is the same, but the token id is `walkin-<number>`, `uid` is null, channel is PHYSICAL.

## QR
Each service's QR contains `qeasy://join?code=<serviceId>`. The in-app scanner is ML Kit's code scanner. The same link is a
deep link in the manifest, so the phone camera can open the app too. Scanning leads to the same `joinAsUser` with channel QR.
Bad QR -> message; unknown service -> message; closed -> message; not logged in -> go to Create account, remember the code,
continue after sign-up.

## Security rules in short
- Users can create only their own profile and only with role `customer`; they can later change only their name.
- Anyone can read services (guests browse). Only admins write them.
- A token can be created only if its number is exactly previous `lastNumber + 1` and the counter is moved in the same
  transaction. Customers can only create their own token (REMOTE/QR, priority 0). Only staff create walk-ins.
- Only staff can update tokens (call/serve/skip are teammates' features).

## Tests
`JoinQueueTest` covers sequential numbers, shared sequence across channels, duplicate joins, 48 simultaneous joins,
closed/missing services and day rollover. Others: ordering, QR parsing, validation, day key.
The fake database (`FakeQueueStore`) checks versions at commit and retries, like Firestore does.

## Questions you may get
- *Why a transaction?* See the first section; without it numbers can repeat.
- *Why is the day in Kathmandu time?* All phones must agree which day's queue they are in.
- *Why token id = uid?* The database itself then prevents two tokens for one person.
- *What if two staff add walk-ins at once?* Same transaction; they get different numbers.
