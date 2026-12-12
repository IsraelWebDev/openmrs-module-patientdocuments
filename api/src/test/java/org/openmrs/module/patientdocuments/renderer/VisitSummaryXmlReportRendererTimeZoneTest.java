/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.patientdocuments.renderer;

import static org.openmrs.module.patientdocuments.reports.VisitSummaryReportManager.DATASET_KEY_VISIT_SUMMARY_FIELDS;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TimeZone;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openmrs.GlobalProperty;
import org.openmrs.Visit;
import org.openmrs.api.context.Context;
import org.openmrs.module.patientdocuments.api.section.VisitSummarySection;
import org.openmrs.module.patientdocuments.common.PatientDocumentsConstants;
import org.openmrs.module.patientdocuments.common.ReportTimeZone;
import org.openmrs.module.patientdocuments.testconfig.GlobalPropertyRestorer;
import org.openmrs.module.reporting.dataset.DataSetColumn;
import org.openmrs.module.reporting.dataset.DataSetRow;
import org.openmrs.module.reporting.dataset.SimpleDataSet;
import org.openmrs.module.reporting.evaluation.EvaluationContext;
import org.openmrs.module.reporting.report.ReportData;
import org.openmrs.test.jupiter.BaseModuleContextSensitiveTest;
import org.springframework.test.util.ReflectionTestUtils;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 * O3-6129: the zone named on the export request is the one every section formats in, for that
 * render only.
 */
public class VisitSummaryXmlReportRendererTimeZoneTest extends BaseModuleContextSensitiveTest {

	private static final String JERUSALEM = "Asia/Jerusalem";

	private static final String NAIROBI = "Africa/Nairobi";

	private final List<String> zonesSeen = new ArrayList<>();

	private GlobalPropertyRestorer globalProperties;

	@BeforeEach
	public void setUp() {
		globalProperties = GlobalPropertyRestorer.capture(ReportTimeZone.TIMEZONE_PROPERTY);
		Context.getAdministrationService().saveGlobalProperty(new GlobalProperty(ReportTimeZone.TIMEZONE_PROPERTY, NAIROBI));
	}

	@AfterEach
	public void tearDown() {
		globalProperties.restore();
	}

	@Test
	public void render_shouldRunSectionsInTheRequestedZone() throws Exception {
		render(JERUSALEM);

		Assertions.assertEquals(Collections.singletonList(JERUSALEM), zonesSeen);
		Assertions.assertEquals(NAIROBI, ReportTimeZone.current().getID(),
		    "the requested zone must not outlive the render");
	}

	@Test
	public void render_withoutARequestedZoneShouldUseTheGlobalProperty() throws Exception {
		render(null);

		Assertions.assertEquals(Collections.singletonList(NAIROBI), zonesSeen);
	}

	@Test
	public void render_withAnInvalidRequestedZoneShouldUseTheGlobalProperty() throws Exception {
		render("Europe/Atlantis");

		Assertions.assertEquals(Collections.singletonList(NAIROBI), zonesSeen);
	}

	private void render(String timezone) throws Exception {
		VisitSummaryXmlReportRenderer renderer = new VisitSummaryXmlReportRenderer();
		ReflectionTestUtils.setField(renderer, "sections", Collections.singletonList(new ZoneRecordingSection()));

		EvaluationContext context = new EvaluationContext();
		context.addParameterValue("visitUuid", "irrelevant");
		if (timezone != null) {
			context.addParameterValue(PatientDocumentsConstants.VISIT_SUMMARY_TIMEZONE_PARAMETER, timezone);
		}
		DataSetRow row = new DataSetRow();
		row.addColumnValue(new DataSetColumn("visit", "Visit", Visit.class), new Visit());
		SimpleDataSet dataSet = new SimpleDataSet(null, null);
		dataSet.addRow(row);
		ReportData reportData = new ReportData();
		reportData.getDataSets().put(DATASET_KEY_VISIT_SUMMARY_FIELDS, dataSet);
		reportData.setContext(context);

		renderer.render(reportData, null, new ByteArrayOutputStream());
	}

	private class ZoneRecordingSection implements VisitSummarySection {

		@Override
		public String getSectionKey() {
			return "zoneRecorder";
		}

		@Override
		public boolean isEnabled() {
			return true;
		}

		@Override
		public void renderXml(Document doc, Element root, Visit visit) {
			TimeZone zone = ReportTimeZone.current();
			zonesSeen.add(zone.getID());
		}
	}
}
