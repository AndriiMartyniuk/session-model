package ua.kpi.iot.session;

/** Relation between the server's view of a component and its actual state. */
public enum Validity {

	/** The server's view matches the actual state. */
	VALID,

	/** The server holds the component although it no longer works. */
	STALE,

	/** The server does not hold the component. */
	ABSENT

}
