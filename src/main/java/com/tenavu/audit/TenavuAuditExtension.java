/*
 * The extension Mule applications declare. Why: it fixes the public names (XML prefix and
 * namespace), which cannot change after the first publication.
 */
package com.tenavu.audit;

import org.mule.runtime.extension.api.annotation.Configurations;
import org.mule.runtime.extension.api.annotation.Extension;
import org.mule.runtime.extension.api.annotation.dsl.xml.Xml;
import org.mule.sdk.api.annotation.JavaVersionSupport;
import org.mule.sdk.api.meta.JavaVersion;

/** Audit events following the tenavu contract. */
@Extension(name = "Tenavu Audit", vendor = "Tenavu")
@Xml(prefix = "tenavu-audit", namespace = "http://tenavu.com/schema/mule/tenavu-audit")
@JavaVersionSupport({JavaVersion.JAVA_17})
@Configurations(TenavuAuditConfig.class)
public class TenavuAuditExtension {
}
