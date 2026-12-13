package ua.kpi.iot.session;

/** First registration-interface operation of the device on the new connection. */
public enum ReturnPath {

	REGISTER,

	/** Update of the registration the device still holds; Register if the server does not know it (4.04). */
	UPDATE

}
