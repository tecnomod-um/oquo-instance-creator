package es.um.dis.tecnomod.oquo.service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Calendar;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.rdf.model.Property;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.RDFS;

import es.um.dis.tecnomod.oquo.dto.ConfigurationInfoDTO;
import es.um.dis.tecnomod.oquo.dto.IssueInfoDTO;
import es.um.dis.tecnomod.oquo.dto.ObservationInfoDTO;
import es.um.dis.tecnomod.oquo.dto.ObservationsInfoDTO;
import es.um.dis.tecnomod.oquo.utils.JenaUtils;
import es.um.dis.tecnomod.oquo.utils.Namespaces;
import es.um.dis.tecnomod.oquo.utils.ScaleConversionJenaUtils;

public class InstanceCreator {



	private static final String OQUO_INSTANCES_DEFAULT_NS = "https://purl.org/oquo-data/";

	/* Quality model and evaluation result entities */
	private static final String HAS_RANKIG_FUNCTION = Namespaces.QM_NS + "hasRankigFunction";
	private static final String RANKING_FUNCTION = Namespaces.QM_NS + "RankingFunction";
	private static final String IS_MEASURED_ON_SCALE = Namespaces.EVAL_NS + "isMeasuredOnScale";
	private static final String FOR_MEASURE = Namespaces.EVAL_NS + "forMeasure";
	private static final String PRODUCED_QUALITY_VALUE = Namespaces.EVAL_NS + "producedQualityValue";
	private static final String OBTAINED_FROM = Namespaces.EVAL_NS + "obtainedFrom";
	private static final String HAS_LITERAL_VALUE = Namespaces.EVAL_NS + "hasLiteralValue";
	private static final String QUALITY_VALUE = Namespaces.EVAL_NS + "QualityValue";
	private static final String INPUT_DATA = Namespaces.EVAL_NS + "inputData";
	private static final String EVALUATION_DATA = Namespaces.EVAL_NS + "EvaluationData";
	private static final String IN_XSD_DATE_TIME = Namespaces.TIME_NS + "inXSDDateTime";
	private static final String INSTANT = Namespaces.TIME_NS + "Instant";
	private static final String EVALUATED_SUBJECT = Namespaces.EVAL_NS + "evaluatedSubject";
	private static final String EVALUATION = Namespaces.EVAL_NS + "Evaluation";
	private static final String EVALUATION_SUBJECT = Namespaces.EVAL_NS + "EvaluationSubject";

	/* OBOE entities */
	private static final String ENTITY = Namespaces.OBOE_NS + "Entity";
	private static final String OBSERVATION = Namespaces.OBOE_NS + "Observation";
	private static final String MEASUREMENT = Namespaces.OBOE_NS + "Measurement";
	private static final String MEASUREMENT_VALUE = Namespaces.OBOE_NS + "MeasuredValue";

	private static final String HAS_MEASUREMENT = Namespaces.OBOE_NS + "hasMeasurement";
	private static final String HAS_VALUE = Namespaces.OBOE_NS + "hasValue";
	private static final String MEASUREMENT_FOR = Namespaces.OBOE_NS + "measurementFor";
	private static final String OF_ENTITY = Namespaces.OBOE_NS + "ofEntity";

	/* IPO entities */
	private static final String ASSET = Namespaces.IPO_NS + "Asset";
	private static final String SYMPTOM = Namespaces.IPO_NS + "Symptom";

	private static final String HAS_HOST_ASSET = Namespaces.IPO_NS + "hasHostAsset";
	private static final String HOST_ASSET_OF = Namespaces.IPO_NS + "hostAssetOf";
	private static final String HAS_CAUSATIVE_ASSET = Namespaces.IPO_NS + "hasCausativeAsset";
	private static final String CAUSATIVE_ASSET_OF = Namespaces.IPO_NS + "causativeAssetOf";
	private static final String INDICATES = Namespaces.IPO_NS + "indicates";
	private static final String INDICATED_BY = Namespaces.IPO_NS + "indicatedBy";

	/* PROV entities */
	private static final String PROV_ACTIVITY = Namespaces.PROV_NS + "Activity";
	private static final String PROV_AGENT = Namespaces.PROV_NS + "Agent";
	private static final String PROV_ENTITY = Namespaces.PROV_NS + "Entity";

	private static final String PROV_GENERATED = Namespaces.PROV_NS + "generated";
	private static final String PROV_WAS_GENERATED_BY = Namespaces.PROV_NS + "wasGeneratedBy";
	private static final String PROV_WAS_ATTRIBUTED_TO = Namespaces.PROV_NS + "wasAttributedTo";
	private static final String PROV_WAS_ASSOCIATED_WITH = Namespaces.PROV_NS + "wasAssociatedWith";

	/* OQUO entities */
	private static final String HAS_DETECTED_ISSUE = Namespaces.OQUO_NS + "hasDetectedIssue";
	private static final String EVALUATION_INPUT_DATA = Namespaces.OQUO_NS + "EvaluationInputData";
	private static final String EVALUATION_CONFIGURATION_DATA = Namespaces.OQUO_NS + "EvaluationConfigurationData";
	private static final String HAS_OBSERVATION = Namespaces.OQUO_NS + "hasObservation";
	private static final String HAS_INPUT_SCALE = Namespaces.OQUO_NS + "hasInputScale";
	private static final String HAS_OUTPUT_SCALE = Namespaces.OQUO_NS + "hasOutputScale";

	/* SCHEMA */
	private static final String SCHEMA_SOFTWARE_VERSION_IRI = Namespaces.SCHEMA_NS + "softwareVersion";

	/* TERMS */
	private static final String TERMS_IS_VERSION_OF_IRI = Namespaces.TERMS_NS  + "isVersionOf";

	/* Commons Text Datatype Ontology entities */
	private static final String HAS_TEXT_VALUE = Namespaces.CMNSTXT_NS + "hasTextValue";

	/* Time ontology */
	private static final String HAS_TIME = Namespaces.TIME_NS + "hasTime";

	/** A quality value pending conversion, and the scales already reached from the quality value it comes from. */
	private static final class PendingConversion {
		final Resource qualityValue;
		final Set<Resource> reachedScales;

		PendingConversion(Resource qualityValue, Set<Resource> reachedScales) {
			this.qualityValue = qualityValue;
			this.reachedScales = reachedScales;
		}
	}



	private static String resolveDataNamespace(String ns) {
	    return (ns == null || ns.trim().isEmpty()) ? OQUO_INSTANCES_DEFAULT_NS : ns;
	}

	public static Model createObservations(ObservationsInfoDTO observationsInfo) {
		return createObservations(observationsInfo, OQUO_INSTANCES_DEFAULT_NS);
	}

	public static void createObservation(Model rdfModel, ObservationInfoDTO observationInfo) {
		createObservation(rdfModel, observationInfo, OQUO_INSTANCES_DEFAULT_NS);
	}

	/**
	 * Create the observations defined in observationsInfo and apply the model located at modelIRI
	 * @param observationsInfo
	 * @param modelIRI
	 * @param oquoDataNamespace
	 * @return an RDF model
	 */
	public static Model createObservationsAndApplyModel(ObservationsInfoDTO observationsInfo, String ontologyIRI, String oquoDataNamespace) {
		Model rdfModel = createObservations(observationsInfo, oquoDataNamespace);
		applyModel(rdfModel, ontologyIRI, oquoDataNamespace);
		return rdfModel;
	}

	/**
	 * Adds to rdfModel the OQUO module at ontologyIRI, together with all the ontologies it imports,
	 * and applies its scale conversions to the quality values of rdfModel.
	 * <p>
	 * Each quality value is converted with every scale conversion whose input scale is the scale of
	 * the value, creating a new quality value on the output scale of the conversion (see
	 * {@link ScaleConversionJenaUtils#applyScaleConversion}). The new quality values are converted in
	 * turn, so conversions can be chained (e.g. from the raw scale of a metric to the scale of a
	 * quality model, and from there to another scale). From each original quality value, at most one
	 * value is created on each scale, which prevents both duplicated values, when several chains reach
	 * the same scale, and infinite loops, when the conversions form a cycle.
	 * <p>
	 * Quality values that are not measured on any scale, or whose value matches no point mapping of a
	 * conversion, are not converted.
	 *
	 * @param rdfModel model with the observations, to which the ontologies and the new quality values
	 *                 are added
	 * @param ontologyIRI IRI, version IRI or location of the OQUO module that describes the
	 *                    observations (e.g. {@code https://purl.org/oquo-huron})
	 * @param oquoDataNamespace namespace in which the new quality values are created
	 */
	public static void applyModel(Model rdfModel, String ontologyIRI, String oquoDataNamespace) {
		Model ontology = JenaUtils.readOntologyWithImports(ontologyIRI);
		rdfModel.add(ontology);

		String resolvedOquoDataNamespace = resolveDataNamespace(oquoDataNamespace);
		Property isMeasuredOnScale = rdfModel.getProperty(IS_MEASURED_ON_SCALE);
		Property hasInputScale = rdfModel.getProperty(HAS_INPUT_SCALE);
		Property hasOutputScale = rdfModel.getProperty(HAS_OUTPUT_SCALE);

		// The initial quality values, each one with the scales reached from it (so far, its own)
		Deque<PendingConversion> pending = new ArrayDeque<>();
		for (Resource qualityValue : rdfModel
				.listResourcesWithProperty(RDF.type, rdfModel.getResource(QUALITY_VALUE)).toList()) {
			Resource scale = qualityValue.getPropertyResourceValue(isMeasuredOnScale);
			if (scale != null) {
				Set<Resource> reachedScales = new HashSet<>();
				reachedScales.add(scale);
				pending.add(new PendingConversion(qualityValue, reachedScales));
			}
		}

		// Converts each quality value with the conversions of its scale, and the converted values in turn,
		// without converting a value twice to the same scale (which also prevents cycles)
		while (!pending.isEmpty()) {
			PendingConversion current = pending.poll();
			Resource scale = current.qualityValue.getPropertyResourceValue(isMeasuredOnScale);
			List<Resource> scaleConversions = rdfModel.listResourcesWithProperty(hasInputScale, scale).toList();
			for (Resource scaleConversion : scaleConversions) {
				Resource outputScale = scaleConversion.getPropertyResourceValue(hasOutputScale);
				if (outputScale == null || current.reachedScales.contains(outputScale)) {
					continue;
				}
				Resource converted = ScaleConversionJenaUtils.applyScaleConversion(rdfModel, current.qualityValue,
						scaleConversion, resolvedOquoDataNamespace);
				if (converted != null) {
					current.reachedScales.add(outputScale);
					pending.add(new PendingConversion(converted, current.reachedScales));
				}
			}
		}
	}



	/**
	 * Create an RDF model with from a list of observation info dto.
	 * @param observationsInfo The observations
	 * @return An RDF model
	 */
	public static Model createObservations(ObservationsInfoDTO observationsInfo, String oquoDataNamespace) {
		Model rdfModel = ModelFactory.createDefaultModel();
		for (ObservationInfoDTO observationInfo : observationsInfo.getObservationsInfoDTO()) {
			createObservation(rdfModel, observationInfo, resolveDataNamespace(oquoDataNamespace));
		}
		return rdfModel;
	}

	/**
	 * Include the triples to represent the observation information into the rdf
	 * model passed as arguments. The model follows the schema of Evaluation Result
	 * Ontology (http://vocab.linkeddata.es/eval/index.html).
	 *
	 * @param rdfModel        The jena model in which the triples will be included.
	 * @param observationInfo The information about the observation.
	 * @see http://vocab.linkeddata.es/eval/index.html
	 */
	public static void createObservation(Model rdfModel, ObservationInfoDTO observationInfo, String oquoDataNamespace) {
		String featureOfInterestIRI = observationInfo.getFeatureOfInterestIRI();
		String featureOfInterestTypeIRI = observationInfo.getFeatureOfInterestTypeIRI();
		String sourceDocumentIRI = observationInfo.getSourceDocumentIRI();
		String sourceDocumentTypeIRI = observationInfo.getSourceDocumentTypeIRI();
		String metricUsedIRI = observationInfo.getMetricUsedIRI();
		String scaleIRI = observationInfo.getScaleIRI();
		String scaleTypeIRI = observationInfo.getScaleTypeIRI();
		String rankingFunctionIRI = observationInfo.getRankingFunctionIRI();
		List<String> details = observationInfo.getDetails();
		Object value = observationInfo.getValue();
		Calendar timestamp = observationInfo.getTimestamp();

		String resolvedOquoDataNamespace = resolveDataNamespace(oquoDataNamespace);
		/* Evaluation result triples */

		/* Evaluation and evaluationSubject */
		String evaluationIRI = resolvedOquoDataNamespace + "evaluation-" + UUID.randomUUID().toString();
		Resource evaluationSubject = rdfModel.createResource(featureOfInterestIRI,
				rdfModel.createResource(EVALUATION_SUBJECT));
		Resource evaluation = rdfModel.createResource(evaluationIRI, rdfModel.createResource(EVALUATION));
		Property evaluatedSubject = rdfModel.createProperty(EVALUATED_SUBJECT);
		rdfModel.add(evaluation, evaluatedSubject, evaluationSubject);
		Resource featureOfInterestType = rdfModel.createResource(featureOfInterestTypeIRI);
		rdfModel.add(evaluationSubject, RDF.type, featureOfInterestType);

		/* Instant */
		String instantIRI = resolvedOquoDataNamespace + "instant-" + UUID.randomUUID().toString();
		Resource instant = rdfModel.createResource(instantIRI, rdfModel.createResource(INSTANT));
		Property inXSDDateTime = rdfModel.createProperty(IN_XSD_DATE_TIME);
		rdfModel.add(instant, inXSDDateTime, rdfModel.createTypedLiteral(timestamp));

		/* Evaluation and instant */
		Property performedOn = rdfModel.createProperty(HAS_TIME);
		if (!rdfModel.contains(evaluation, performedOn)) {
			rdfModel.add(evaluation, performedOn, instant);
		}

		/*
		 * Evaluation and EvaluationInputData. We used this to store the source ontology
		 * IRI
		 */
		Property inputData = rdfModel.createProperty(INPUT_DATA);
		if (sourceDocumentIRI != null) {
			Resource evaluationInputData = rdfModel.createResource(sourceDocumentIRI);
			if (sourceDocumentTypeIRI != null && !sourceDocumentTypeIRI.trim().isEmpty()) {
				rdfModel.add(evaluationInputData, RDF.type, rdfModel.createResource(sourceDocumentTypeIRI));
			}
			rdfModel.add(evaluationInputData, RDF.type, rdfModel.createResource(EVALUATION_DATA));
			rdfModel.add(evaluationInputData, RDF.type, rdfModel.createResource(EVALUATION_INPUT_DATA));
			rdfModel.add(evaluation, inputData, evaluationInputData);
		}

		/*
		 * Evaluation and EvaluationConfigurationData. We used this to store the
		 * configuration used in this evaluation
		 */
		if (observationInfo.getConfigurationDataList() != null) {
			for (ConfigurationInfoDTO configurationInfoDTO : observationInfo.getConfigurationDataList()) {
				Resource evaluationConfigurationData = rdfModel.createResource(
						configurationInfoDTO.getConfigurationIRI(), rdfModel.createResource(EVALUATION_DATA));
				rdfModel.add(evaluationConfigurationData, RDF.type,
						rdfModel.createResource(EVALUATION_CONFIGURATION_DATA));
				rdfModel.addLiteral(evaluationConfigurationData, rdfModel.createProperty(HAS_TEXT_VALUE),
						rdfModel.createLiteral(configurationInfoDTO.getSerializedConfiguration()));
				rdfModel.add(evaluation, inputData, evaluationConfigurationData);
			}
		}

		/* Quality value */
		String qualityValueIRI = resolvedOquoDataNamespace + "qualityValue-" + UUID.randomUUID().toString();
		Resource qualityValue = rdfModel.createResource(qualityValueIRI, rdfModel.createResource(QUALITY_VALUE));
		Property hasLiteralValue = rdfModel.createProperty(HAS_LITERAL_VALUE);
		rdfModel.add(qualityValue, hasLiteralValue, rdfModel.createTypedLiteral(value));

		/* Quality value and comments (details) */
		if (details != null && !details.isEmpty()) {
			for (String detail : details) {
				rdfModel.add(qualityValue, RDFS.comment, rdfModel.createTypedLiteral(detail));
			}
		}

		/* Quality value and evaluation */
		Property obtainedFrom = rdfModel.createProperty(OBTAINED_FROM);
		Property producedQualityValue = rdfModel.createProperty(PRODUCED_QUALITY_VALUE);
		rdfModel.add(qualityValue, obtainedFrom, evaluation);
		rdfModel.add(evaluation, producedQualityValue, qualityValue);

		/* Quality value and quality measure */
		String qualityMeasureIRI = resolvedOquoDataNamespace + "metric-" + UUID.randomUUID().toString();
		Resource qualityMeasure = rdfModel.createResource(qualityMeasureIRI, rdfModel.createResource(metricUsedIRI));
		Property forMeasure = rdfModel.createProperty(FOR_MEASURE);
		rdfModel.add(qualityValue, forMeasure, qualityMeasure);

		/* Measurement scale */
		Resource measurementScale = rdfModel.createResource(scaleIRI, rdfModel.createResource(scaleTypeIRI));

		/* Measurement scale and quality value */
		Property isMeasuredOnScale = rdfModel.createProperty(IS_MEASURED_ON_SCALE);
		rdfModel.add(qualityValue, isMeasuredOnScale, measurementScale);

		/* Ranking function */
		Resource rankingFunction = rdfModel.createResource(rankingFunctionIRI,
				rdfModel.createResource(RANKING_FUNCTION));

		/* Measurement scale and ranking function */
		Property hasRankingFunction = rdfModel.createProperty(HAS_RANKIG_FUNCTION);
		rdfModel.add(measurementScale, hasRankingFunction, rankingFunction);

		/* QualityMeasure and measurement scale */
		Property hasScale = rdfModel.createProperty(Namespaces.QM_NS + "hasScale");
		rdfModel.add(qualityMeasure, hasScale, measurementScale);

		/* OBOE triples */
		/* Entity */
		rdfModel.add(evaluationSubject, RDF.type, rdfModel.createResource(ENTITY));

		/* Measurement value */
		rdfModel.add(qualityValue, RDF.type, rdfModel.createResource(MEASUREMENT_VALUE));

		/* Observation */
		String observationIRI = resolvedOquoDataNamespace + "observation-" + UUID.randomUUID().toString();
		Resource observation = rdfModel.createResource(observationIRI, rdfModel.createResource(OBSERVATION));
		rdfModel.add(observation, rdfModel.createProperty(OF_ENTITY), evaluationSubject);
		rdfModel.add(evaluation, rdfModel.createProperty(HAS_OBSERVATION), observation);
		rdfModel.add(observation, performedOn, instant);

		/* Measurement */
		rdfModel.add(qualityMeasure, RDF.type, rdfModel.createResource(MEASUREMENT));
		rdfModel.add(qualityMeasure, rdfModel.createProperty(MEASUREMENT_FOR), observation);
		rdfModel.add(observation, rdfModel.createProperty(HAS_MEASUREMENT), qualityMeasure);
		rdfModel.add(qualityMeasure, rdfModel.createProperty(HAS_VALUE), qualityValue);

		/* IPO triples (issues) */

		List<IssueInfoDTO> issuesInfoDTO = observationInfo.getIssues();
		if (issuesInfoDTO != null && !issuesInfoDTO.isEmpty()) {
			rdfModel.add(observation, RDF.type, rdfModel.createResource(SYMPTOM));
			for (IssueInfoDTO issueInfoDTO : issuesInfoDTO) {
				Resource hostAsset = rdfModel.createResource(issueInfoDTO.getHostAsset(),
						rdfModel.createResource(ASSET));
				/* Issue */
				String issueIRI = resolvedOquoDataNamespace + "issue-" + UUID.randomUUID().toString();
				String message = issueInfoDTO.getMessage();
				Resource issue = rdfModel.createResource(issueIRI,
						rdfModel.createResource(issueInfoDTO.getIssueType()));

				/* Issue rdfs:comment message */
				if (message != null && !message.trim().isEmpty()) {
					rdfModel.add(issue, RDFS.comment, message);
				}

				/* Issue hasHostAsset Asset */
				rdfModel.add(issue, rdfModel.createProperty(HAS_HOST_ASSET), hostAsset);

				/* Asset hostAssetOf Issue */
				rdfModel.add(hostAsset, rdfModel.createProperty(HOST_ASSET_OF), issue);

				/* Evaluation hasDetectedIssue Issue */
				rdfModel.add(evaluation, rdfModel.createProperty(HAS_DETECTED_ISSUE), issue);

				/* observation indicates Issue */
				rdfModel.add(observation, rdfModel.createProperty(INDICATES), issue);

				/* issue indicated by observation */
				rdfModel.add(issue, rdfModel.createProperty(INDICATED_BY), observation);

				/* If there is causative asset... */
				if (issueInfoDTO.getCausativeAsset() != null && !issueInfoDTO.getCausativeAsset().isEmpty()) {
					Resource causativeAsset = rdfModel.createResource(issueInfoDTO.getCausativeAsset(),
							rdfModel.createResource(ASSET));

					/* Issue hasCausativeAsset Asset */
					rdfModel.add(issue, rdfModel.createProperty(HAS_CAUSATIVE_ASSET), causativeAsset);

					/* Asset causativeAssetOf Issue */
					rdfModel.add(causativeAsset, rdfModel.createProperty(CAUSATIVE_ASSET_OF), issue);
				}
			}
		}

		/* PROV triples */
		rdfModel.add(evaluation, RDF.type, rdfModel.createResource(PROV_ACTIVITY));
		rdfModel.add(qualityValue, RDF.type, rdfModel.createResource(PROV_ENTITY));

		rdfModel.add(evaluation, rdfModel.createProperty(PROV_GENERATED), qualityValue);
		rdfModel.add(qualityValue, rdfModel.createProperty(PROV_WAS_GENERATED_BY), evaluation);

		if(observationInfo.getAgentIRI() != null && !observationInfo.getAgentIRI().trim().isEmpty()) {
			Resource agentResource = getAgentResource(rdfModel, observationInfo.getAgentIRI(), observationInfo.getAgentVersion(), observationInfo.getAgentTypeIRI(), resolvedOquoDataNamespace);

			rdfModel.add(evaluation, rdfModel.createProperty(PROV_WAS_ASSOCIATED_WITH), agentResource);
			rdfModel.add(qualityValue, rdfModel.createProperty(PROV_WAS_ATTRIBUTED_TO), agentResource);
		}
	}


	private static Resource getAgentResource(Model rdfModel, String agentIRI, String agentVersion, String agentTypeIRI, String namespace) {
		Resource agentResource = null;
		if (agentVersion == null || agentVersion.trim().isEmpty()) {
			agentResource = rdfModel.createResource(agentIRI);
		} else {
			String key = agentIRI + "|" + agentVersion;
			String agentResolvedIRI = namespace + "agent-" + UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
			agentResource = rdfModel.createResource(agentResolvedIRI);
			rdfModel.add(agentResource, rdfModel.createProperty(SCHEMA_SOFTWARE_VERSION_IRI), agentVersion);
			rdfModel.add(agentResource, rdfModel.createProperty(TERMS_IS_VERSION_OF_IRI), rdfModel.createResource(agentIRI));
		}

		if (agentTypeIRI != null && !agentTypeIRI.trim().isEmpty()) {
			rdfModel.add(agentResource, RDF.type, rdfModel.createResource(agentTypeIRI));
		} else {
			rdfModel.add(agentResource, RDF.type, rdfModel.createResource(PROV_AGENT));
		}

		return agentResource;
	}

	/**
	 * Generates the IRI for an evaluation instance. This IRI depends on the feature
	 * of interest and the ontology version IRI
	 *
	 * @param observationInfo The observation info dto object.
	 * @return The IRI to use for the evaluation instance.
	 */
	public static String getEvaluationIRI(ObservationInfoDTO observationInfo, String oquoDataNamespace) {
		String str = observationInfo.getFeatureOfInterestIRI() + observationInfo.getSourceDocumentIRI();
		UUID id = UUID.nameUUIDFromBytes(str.getBytes());
		String evaluationIRI = resolveDataNamespace(oquoDataNamespace) + "evaluation-" + id.toString();
		return evaluationIRI;
	}

	public static String getEvaluationIRI(ObservationInfoDTO observationInfo) {
	    return getEvaluationIRI(observationInfo, OQUO_INSTANCES_DEFAULT_NS);
	}

}
