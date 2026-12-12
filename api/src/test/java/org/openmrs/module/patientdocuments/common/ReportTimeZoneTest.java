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

import java.util.TimeZone;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openmrs.GlobalProperty;
import org.openmrs.api.context.Context;
import org.openmrs.module.patientdocuments.testconfig.GlobalPropertyRestorer;
import org.openmrs.test.jupiter.BaseModuleContextSensitiveTest;

/**
 * Which zone a document prints in: the request's, then the global property's, then the
 * server's, skipping any that are not real zones.
 */
public class ReportTimeZoneTest extends BaseModuleContextSensitiveTest {

	private static final String JERUSALEM = "Asia/Jerusalem";

	private static final String NAIROBI = "Africa/Nairobi";

	private GlobalPropertyRestorer globalProperties;

	@BeforeEach
	public void setUp() {
		globalProperties = GlobalPropertyRestorer.capture(ReportTimeZone.TIMEZONE_PROPERTY);
		setTimeZoneProperty("");
	}

	@AfterEach
	public void tearDown() {
		globalProperties.restore();
	}

	@Test
	public void resolve_shouldPreferTheRequestedZoneOverTheGlobalProperty() {
		setTimeZoneProperty(NAIROBI);

		Assertions.assertEquals(JERUSALEM, ReportTimeZone.resolve(JERUSALEM).getID());
	}

	@Test
	public void resolve_shouldFallBackToTheGlobalPropertyWhenNoZoneIsRequested() {
		setTimeZoneProperty(NAIROBI);

		Assertions.assertEquals(NAIROBI, ReportTimeZone.resolve(null).getID());
		Assertions.assertEquals(NAIROBI, ReportTimeZone.resolve("  ").getID());
	}

	/** TimeZone.getTimeZone() would quietly turn this into GMT; it must be skipped instead. */
	@Test
	public void resolve_shouldSkipAnInvalidRequestedZone() {
		setTimeZoneProperty(NAIROBI);

		Assertions.assertEquals(NAIROBI, ReportTimeZone.resolve("Mars/Olympus_Mons").getID());
	}

	@Test
	public void resolve_shouldFallBackToTheServerZoneWhenNothingValidIsConfigured() {
		setTimeZoneProperty("not a zone");

		Assertions.assertEquals(TimeZone.getDefault().getID(), ReportTimeZone.resolve("also not a zone").getID());
	}

	@Test
	public void resolve_shouldTrimTheRequestedZone() {
		Assertions.assertEquals(JERUSALEM, ReportTimeZone.resolve(" " + JERUSALEM + " ").getID());
	}

	@Test
	public void current_shouldUseTheConfiguredFallbackOutsideARender() {
		setTimeZoneProperty(NAIROBI);

		Assertions.assertEquals(NAIROBI, ReportTimeZone.current().getID());
	}

	@Test
	public void withZone_shouldExposeTheZoneOnlyForTheDurationOfTheWork() {
		TimeZone jerusalem = TimeZone.getTimeZone(JERUSALEM);

		String seen = ReportTimeZone.withZone(jerusalem, () -> ReportTimeZone.current().getID());

		Assertions.assertEquals(JERUSALEM, seen);
		Assertions.assertEquals(TimeZone.getDefault().getID(), ReportTimeZone.current().getID(),
		    "the zone must not leak to later work on this (pooled) thread");
	}

	@Test
	public void withZone_shouldRestoreTheOuterZoneAfterNestedWorkAndOnFailure() {
		TimeZone jerusalem = TimeZone.getTimeZone(JERUSALEM);
		TimeZone nairobi = TimeZone.getTimeZone(NAIROBI);

		ReportTimeZone.withZone(jerusalem, () -> {
			Assertions.assertThrows(IllegalStateException.class, () -> ReportTimeZone.withZone(nairobi, () -> {
				throw new IllegalStateException("render failed");
			}));
			Assertions.assertEquals(JERUSALEM, ReportTimeZone.current().getID());
			return null;
		});
	}

	private void setTimeZoneProperty(String value) {
		Context.getAdministrationService().saveGlobalProperty(new GlobalProperty(ReportTimeZone.TIMEZONE_PROPERTY, value));
	}
}
