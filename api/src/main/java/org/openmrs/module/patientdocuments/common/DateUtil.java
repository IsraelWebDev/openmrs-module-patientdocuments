/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.patientdocuments.common;

import java.text.SimpleDateFormat;
import java.util.Date;

public final class DateUtil {

	public static final String DATE_PATTERN = "yyyy-MM-dd";

	public static final String TIME_PATTERN = "HH:mm";

	public static final String DATE_TIME_PATTERN = DATE_PATTERN + " " + TIME_PATTERN;

	private DateUtil() {
	}

	/**
	 * Server zone, like {@link #formatTime}: date-only values (birthdates, onset dates, date
	 * obs) are calendar values stored as server-local midnight, and converting them to another
	 * zone would print the day before or after.
	 */
	public static String formatDate(Date date) {
		return date == null ? null : new SimpleDateFormat(DATE_PATTERN).format(date);
	}

	public static String formatTime(Date date) {
		return date == null ? null : new SimpleDateFormat(TIME_PATTERN).format(date);
	}

	/** A point in time, so it is printed in {@link ReportTimeZone#current()} to match what the user saw in the app. */
	public static String formatDateTime(Date date) {
		if (date == null) {
			return null;
		}
		SimpleDateFormat format = new SimpleDateFormat(DATE_TIME_PATTERN);
		format.setTimeZone(ReportTimeZone.current());
		return format.format(date);
	}
}
