# session-model

Executable form of sections 4–5 of article 1: a session-state model of a device in a stateful IoT gateway, with
disturbances as operators over the sessions and the device's return path as an input.

Plain Java 25 library, no dependencies, no I/O.

```java
Outcome outcome = SessionModel.predict(Disturbance.INSTANCE_CRASH,
        Configuration.of(Placement.EXTERNAL_SYNC), ReturnPath.UPDATE, 2);
outcome.afterDisturbance();  // validity of each component before the device returns
outcome.afterReturn();       // and after it
outcome.work();              // handshakes, Register, Update, Observe
outcome.unrecoverable();     // lost for good
outcome.silentlyBroken();    // registered, but the observations do not work
```

| Type | Article |
|---|---|
| `Component` (owner, scope) | session tuple, table 1 |
| `Validity` | `VALID`, `STALE`, `ABSENT` |
| `Placement`, `Configuration` | table 2; when the server observes again |
| `Disturbance` | loss mapping, table 3 |
| `ReturnPath` | Register or Update |
| `SessionModel`, `Outcome`, `Work` | equations 5–10 |
| `StalenessWindow` | equation 11 |

Costs are parameters (`Work.CostTable`), to be measured in experiment E1; the library contains no default values.

Not modelled: disturbances that keep connections open, a device that returns after its registration expired, a device
that sends neither Register nor Update.

```bash
./gradlew build
./gradlew -q predictions          # CSV for experiment E3; --args=5 for five observations per device
```
