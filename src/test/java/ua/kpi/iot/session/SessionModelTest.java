package ua.kpi.iot.session;

import java.util.EnumSet;
import java.util.OptionalDouble;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import ua.kpi.iot.session.Configuration.RestorePolicy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static ua.kpi.iot.session.Component.*;
import static ua.kpi.iot.session.Validity.*;

class SessionModelTest {

	private static final int M = 2;

	/** The disturbance table of article 1, section 5.2, written by hand and not derived from the code. */
	@ParameterizedTest
	@CsvSource({
			// disturbance, placement, tls, registration, observations, queue, in flight, route
			"CONNECTION_LOSS, MEMORY, ABSENT, STALE, STALE, VALID, ABSENT, STALE",
			"CONNECTION_LOSS, EXTERNAL_SYNC, ABSENT, STALE, STALE, VALID, ABSENT, STALE",
			"INSTANCE_CRASH, MEMORY, ABSENT, ABSENT, ABSENT, ABSENT, ABSENT, STALE",
			"INSTANCE_CRASH, EXTERNAL_SYNC, ABSENT, STALE, STALE, VALID, ABSENT, STALE",
			"INSTANCE_CRASH, EXTERNAL_ASYNC, ABSENT, STALE, STALE, VALID, ABSENT, STALE",
			"DRAIN_REMOVING_REGISTRATION, EXTERNAL_SYNC, ABSENT, ABSENT, ABSENT, VALID, VALID, ABSENT",
			"DRAIN_KEEPING_REGISTRATION, EXTERNAL_SYNC, ABSENT, STALE, ABSENT, VALID, VALID, ABSENT",
			"DRAIN_KEEPING_REGISTRATION, MEMORY, ABSENT, ABSENT, ABSENT, ABSENT, VALID, ABSENT",
			"DEVICE_RESTART, MEMORY, ABSENT, STALE, STALE, VALID, ABSENT, STALE" })
	void disturbanceTable(Disturbance disturbance, Placement placement, Validity tls, Validity registration,
			Validity observations, Validity queue, Validity inFlight, Validity route) {
		var loss = disturbance.loss(Configuration.of(placement), false);
		assertEquals(tls, loss.get(TLS));
		assertEquals(registration, loss.get(REGISTRATION));
		assertEquals(observations, loss.get(OBSERVATIONS));
		assertEquals(queue, loss.get(QUEUE));
		assertEquals(inFlight, loss.get(IN_FLIGHT));
		assertEquals(route, loss.get(ROUTE));
	}

	/** For devices that register again, placement changes what is stale but not the work for REG and CONN components. */
	@ParameterizedTest
	@EnumSource(Placement.class)
	void crashWorkWithRegisterDoesNotDependOnPlacement(Placement placement) {
		Outcome outcome = SessionModel.predict(Disturbance.INSTANCE_CRASH, Configuration.of(placement),
				ReturnPath.REGISTER, M);
		assertEquals(new Work(1, 0, 1, 0, M), outcome.work());
		assertFalse(outcome.silentlyBroken());
	}

	/** Losing the registration makes the server answer 4.04, and the fallback Register restores the observations. */
	@Test
	void updateAfterCrashRecoversWithStateInMemory() {
		Outcome outcome = SessionModel.predict(Disturbance.INSTANCE_CRASH, Configuration.of(Placement.MEMORY),
				ReturnPath.UPDATE, M);
		assertEquals(new Work(1, 0, 1, 1, M), outcome.work());
		assertEquals(VALID, outcome.afterReturn().get(OBSERVATIONS));
	}

	/** Keeping the registration makes the same Update succeed, and the observations stay broken. */
	@ParameterizedTest
	@EnumSource(names = { "EXTERNAL_SYNC", "EXTERNAL_ASYNC" })
	void updateAfterCrashIsSilentlyBrokenWithExternalState(Placement placement) {
		Outcome outcome = SessionModel.predict(Disturbance.INSTANCE_CRASH, Configuration.of(placement),
				ReturnPath.UPDATE, M);
		assertEquals(new Work(1, 0, 0, 1, 0), outcome.work());
		assertEquals(STALE, outcome.afterReturn().get(OBSERVATIONS));
		assertTrue(outcome.silentlyBroken());
	}

	@ParameterizedTest
	@EnumSource(Placement.class)
	void updateAfterConnectionLossIsSilentlyBrokenWithAnyPlacement(Placement placement) {
		assertTrue(SessionModel
			.predict(Disturbance.CONNECTION_LOSS, Configuration.of(placement), ReturnPath.UPDATE, M)
			.silentlyBroken());
	}

	/** Cooperative shutdown does not help by itself: the registration must go together with the observations. */
	@Test
	void drainMustRemoveTheRegistration() {
		Configuration external = Configuration.of(Placement.EXTERNAL_SYNC);
		assertTrue(SessionModel
			.predict(Disturbance.DRAIN_KEEPING_REGISTRATION, external, ReturnPath.UPDATE, M)
			.silentlyBroken());
		assertFalse(SessionModel
			.predict(Disturbance.DRAIN_REMOVING_REGISTRATION, external, ReturnPath.UPDATE, M)
			.silentlyBroken());
	}

	@Test
	void restoringOnNewConnectionNeverLeavesASessionBroken() {
		for (Disturbance disturbance : Disturbance.values()) {
			for (Placement placement : Placement.values()) {
				for (ReturnPath path : ReturnPath.values()) {
					Configuration configuration = Configuration.of(placement)
						.restoring(RestorePolicy.ON_NEW_CONNECTION);
					assertFalse(SessionModel.predict(disturbance, configuration, path, M).silentlyBroken());
				}
			}
		}
	}

	@Test
	void restartedDeviceAlwaysRegistersWithAFullHandshake() {
		Outcome outcome = SessionModel.predict(Disturbance.DEVICE_RESTART, Configuration.of(Placement.EXTERNAL_SYNC),
				ReturnPath.UPDATE, M);
		assertEquals(new Work(1, 0, 1, 0, M), outcome.work());
	}

	@Test
	void sharedTlsCacheAllowsResumptionAfterCrash() {
		Configuration shared = new Configuration(Placement.MEMORY, Placement.MEMORY, Placement.EXTERNAL_SYNC,
				RestorePolicy.ON_REGISTER);
		assertEquals(1, SessionModel.predict(Disturbance.INSTANCE_CRASH, shared, ReturnPath.REGISTER, M)
			.work()
			.resumedHandshakes());
	}

	@Test
	void changesWithinTheReplicationLagAreLostAsInMemory() {
		Outcome lagged = SessionModel.predict(Disturbance.INSTANCE_CRASH, Configuration.of(Placement.EXTERNAL_ASYNC),
				ReturnPath.UPDATE, M, true);
		Outcome memory = SessionModel.predict(Disturbance.INSTANCE_CRASH, Configuration.of(Placement.MEMORY),
				ReturnPath.UPDATE, M);
		assertEquals(memory, lagged);
	}

	@Test
	void unrecoverableComponentsAreReportedBesideTheWork() {
		assertEquals(EnumSet.of(QUEUE, IN_FLIGHT),
				SessionModel.predict(Disturbance.INSTANCE_CRASH, Configuration.of(Placement.MEMORY),
						ReturnPath.REGISTER, M)
					.unrecoverable());
		assertEquals(EnumSet.of(IN_FLIGHT),
				SessionModel.predict(Disturbance.INSTANCE_CRASH, Configuration.of(Placement.EXTERNAL_SYNC),
						ReturnPath.REGISTER, M)
					.unrecoverable());
	}

	@Test
	void costIsLinearInTheNumberOfObservations() {
		// arbitrary numbers: checks the arithmetic, not a measurement
		Work.CostTable cost = new Work.CostTable(100, 10, 5, 3, 2, 1);
		assertEquals(100 + 5 + 2 + 4, new Work(1, 0, 1, 0, 4).cost(cost));
		assertEquals(10 + 3, new Work(0, 1, 0, 1, 0).cost(cost));
	}

	@Test
	void stalenessWindows() {
		StalenessWindow returnsInTime = new StalenessWindow(5, -10, 60, 2);
		assertEquals(5, returnsInTime.registration());
		assertEquals(OptionalDouble.of(5), returnsInTime.observations(true, OptionalDouble.empty()));
		assertEquals(OptionalDouble.of(500), returnsInTime.observations(false, OptionalDouble.of(500)));
		assertEquals(OptionalDouble.empty(), returnsInTime.observations(false, OptionalDouble.empty()));

		StalenessWindow returnsTooLate = new StalenessWindow(100, -10, 60, 2);
		assertEquals(52, returnsTooLate.registration());
		assertEquals(OptionalDouble.of(52), returnsTooLate.observations(false, OptionalDouble.empty()));
	}

}
