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

import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.TimeZone;
import java.util.function.Supplier;

import org.apache.commons.lang3.StringUtils;
import org.openmrs.util.ConfigUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The timezone printed documents format their timestamps in.
 * <p>
 * Stored instants are formatted in the first valid zone of: the zone the request named
 * (the browser's zone, so the document matches what the user saw in the app), the
 * {@value #TIMEZONE_PROPERTY} global property, and the server's default zone. An invalid
 * zone is logged and skipped rather than failing the document.
 * <p>
 * The requested zone is held for the current thread only while a render runs (see
 * {@link #withZone}), because sections are shared singletons whose rendering API carries no
 * request; widening that API for one value would break every third-party section.
 */
public final class ReportTimeZone {

	private static final Logger log = LoggerFactory.getLogger(ReportTimeZone.class);

	public static final String TIMEZONE_PROPERTY = "report.timezone";

	private static final ThreadLocal<TimeZone> CURRENT = new ThreadLocal<>();

	private ReportTimeZone() {
	}

	/** The zone for the render running on this thread, or the configured fallback outside one. */
	public static TimeZone current() {
		TimeZone zone = CURRENT.get();
		return zone != null ? zone : resolve(null);
	}

	/**
	 * Resolves the zone for a request: {@code requested} if it names a valid zone, else the
	 * global property if valid, else the server default. Never returns null.
	 */
	public static TimeZone resolve(String requested) {
		TimeZone zone = parse(requested, "request parameter");
		if (zone == null) {
			zone = parse(ConfigUtil.getProperty(TIMEZONE_PROPERTY), "global property '" + TIMEZONE_PROPERTY + "'");
		}
		return zone != null ? zone : TimeZone.getDefault();
	}

	/** Runs {@code work} with {@code zone} as {@link #current()} on this thread, then restores the previous zone. */
	public static <T> T withZone(TimeZone zone, Supplier<T> work) {
		TimeZone previous = CURRENT.get();
		CURRENT.set(zone);
		try {
			return work.get();
		}
		finally {
			if (previous == null) {
				CURRENT.remove();
			} else {
				CURRENT.set(previous);
			}
		}
	}

	// TimeZone.getTimeZone() silently maps an unknown ID to GMT, which would turn a typo into
	// a wrong but plausible-looking time; ZoneId.of() rejects it instead.
	private static TimeZone parse(String id, String source) {
		if (StringUtils.isBlank(id)) {
			return null;
		}
		try {
			return TimeZone.getTimeZone(ZoneId.of(id.trim()));
		}
		catch (DateTimeException e) {
			log.warn("Ignoring invalid timezone '{}' from {}", id, source);
			return null;
		}
	}
}
