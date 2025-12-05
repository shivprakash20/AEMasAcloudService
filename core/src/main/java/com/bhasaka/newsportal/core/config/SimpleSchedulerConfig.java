package com.bhasaka.newsportal.core.config;

import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.AttributeType;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

/**
 * Config for Simple Page Listing Scheduler
 * @author Tarun
 */
@ObjectClassDefinition(
        name = "Simple Page Listing Scheduler Configuration",
        description = "Scheduler that logs page title & path for given root using cron expression"
)
public @interface SimpleSchedulerConfig {

    @AttributeDefinition(name = "Enable Scheduler",
            description = "Turn scheduler ON / OFF", type = AttributeType.BOOLEAN)
    boolean enabled() default true;

    @AttributeDefinition(name = "Cron Expression",
            description = "CRON for scheduler (Example: Every 30 min = 0 0/30 * * * ?)", type = AttributeType.STRING)
    String scheduler_expression() default "0 0/30 * * * ?";

    @AttributeDefinition(name = "Root Path", description = "Path from where pages will be listed",
            type = AttributeType.STRING) String rootPath() default "/content/AEMasAcloudService/us/en";
}
