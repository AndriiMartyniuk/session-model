package ua.kpi.iot.session;

/** Where a server-side component is kept. */
public enum Placement {

	/** Memory of the instance: lost with it. */
	MEMORY,

	/** External store, written before the operation is acknowledged: loss window 0. */
	EXTERNAL_SYNC,

	/** Memory with an asynchronous external replica: changes younger than the replication lag can be lost. */
	EXTERNAL_ASYNC;

	/** @param withinLag the component changed less than the replication lag before the crash */
	boolean survivesCrash(boolean withinLag) {
		return switch (this) {
			case MEMORY -> false;
			case EXTERNAL_SYNC -> true;
			case EXTERNAL_ASYNC -> !withinLag;
		};
	}

}
