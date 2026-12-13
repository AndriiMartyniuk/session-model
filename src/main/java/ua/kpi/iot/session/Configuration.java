package ua.kpi.iot.session;

/**
 * Server software under study.
 *
 * @param sessions placement of registrations and observations
 * @param queue placement of deferred operations
 * @param tlsCache placement of the TLS session cache; memory unless the instances share it
 * @param restore when the server observes again
 */
public record Configuration(Placement sessions, Placement queue, Placement tlsCache, RestorePolicy restore) {

	public enum RestorePolicy {

		/** Only after Register: what LwM2M Core 1.2.2, 6.4.1 requires. */
		ON_REGISTER,

		/** After Register and after an Update that arrives over a new connection. */
		ON_NEW_CONNECTION

	}

	/** Registrations, observations and queue in {@code placement}, TLS cache in memory, specification behaviour. */
	public static Configuration of(Placement placement) {
		return new Configuration(placement, placement, Placement.MEMORY, RestorePolicy.ON_REGISTER);
	}

	public Configuration restoring(RestorePolicy policy) {
		return new Configuration(sessions, queue, tlsCache, policy);
	}

}
