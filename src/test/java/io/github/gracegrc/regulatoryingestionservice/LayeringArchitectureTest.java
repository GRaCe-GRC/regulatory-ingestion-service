package io.github.gracegrc.regulatoryingestionservice;

import static com.tngtech.archunit.base.DescribedPredicate.alwaysTrue;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.springframework.web.bind.annotation.RestController;

@AnalyzeClasses(packages = LayeringArchitectureTest.BASE, importOptions = ImportOption.DoNotIncludeTests.class)
class LayeringArchitectureTest {

	static final String BASE = "io.github.gracegrc.regulatoryingestionservice";

	@ArchTest
	static final ArchRule servicePiecesDoNotUseTheDomain = noClasses().that()
		.resideInAPackage(BASE + ".service..")
		.should()
		.dependOnClassesThat()
		.resideInAPackage(BASE + ".domain..");

	@ArchTest
	static final ArchRule servicePiecesDoNotUseEachOther = slices().matching(BASE + ".service.(*)..")
		.namingSlices("service/$1")
		.should()
		.notDependOnEachOther()
		.ignoreDependency(alwaysTrue(), resideInAPackage(BASE + ".service.model.."));

	@ArchTest
	static final ArchRule controllersUseOnlyDomainServices = noClasses().that()
		.areAnnotatedWith(RestController.class)
		.should()
		.dependOnClassesThat()
		.resideInAPackage(BASE + ".service..");

}
