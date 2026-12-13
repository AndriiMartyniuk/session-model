package ua.kpi.iot.session;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

import static ua.kpi.iot.session.Component.*;
import static ua.kpi.iot.session.Validity.*;

/**
 * Loss mapping of a disturbance for one affected session: the validity of each component right after the disturbance,
 * before the device returns. All disturbances here break the connection of the affected device; those that do not (for
 * example consumer rebalancing on the event bus) are outside the model.
 */
public enum Disturbance {

	/** The connection is lost without Deregister, both sides stay alive (also: access-network outage). */
	CONNECTION_LOSS(true, false),

	/** The instance stops without any hand-over. */
	INSTANCE_CRASH(false, false),

	/** The instance is drained: it finishes operations in flight, cancels observations and removes registrations. */
	DRAIN_REMOVING_REGISTRATION(false, true),

	/** As above, but registrations are left in the store (if it is external). */
	DRAIN_KEEPING_REGISTRATION(false, true),

	/** The device restarts without Deregister and loses its own state. */
	DEVICE_RESTART(true, false);

	private final boolean instanceSurvives;

	private final boolean controlled;

	Disturbance(boolean instanceSurvives, boolean controlled) {
		this.instanceSurvives = instanceSurvives;
		this.controlled = controlled;
	}

	/** @param withinLag see {@link Placement#EXTERNAL_ASYNC}; ignored for other placements and disturbances */
	public Map<Component, Validity> loss(Configuration configuration, boolean withinLag) {
		Map<Component, Validity> state = new EnumMap<>(Component.class);
		state.put(TLS, ABSENT);
		if (controlled) {
			// a drain waits for the replica, so the lag does not matter
			boolean kept = this == DRAIN_KEEPING_REGISTRATION && configuration.sessions() != Placement.MEMORY;
			state.put(REGISTRATION, kept ? STALE : ABSENT);
			state.put(OBSERVATIONS, ABSENT);
			state.put(QUEUE, configuration.queue() != Placement.MEMORY ? VALID : ABSENT);
			state.put(IN_FLIGHT, VALID);
			state.put(ROUTE, ABSENT);
		}
		else {
			boolean sessionsKept = instanceSurvives || configuration.sessions().survivesCrash(withinLag);
			boolean queueKept = instanceSurvives || configuration.queue().survivesCrash(withinLag);
			state.put(REGISTRATION, sessionsKept ? STALE : ABSENT);
			state.put(OBSERVATIONS, sessionsKept ? STALE : ABSENT);
			state.put(QUEUE, queueKept ? VALID : ABSENT);
			state.put(IN_FLIGHT, ABSENT);
			state.put(ROUTE, STALE);
		}
		return Collections.unmodifiableMap(state);
	}

	/** Whether the next handshake can resume the TLS session: both sides must still hold it. */
	public boolean tlsResumable(Configuration configuration) {
		return this != DEVICE_RESTART && (instanceSurvives || configuration.tlsCache() != Placement.MEMORY);
	}

	/** Whether the device still knows its registration and so can return with an Update. */
	public boolean deviceKeepsRegistration() {
		return this != DEVICE_RESTART;
	}

}
