package cc.kertaskerja.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.tags.Tag;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.GlobalOpenApiCustomizer;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.stream.Stream;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI realisasiPemdaOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Realisasi Pemda Service API")
                        .description("Dokumentasi API untuk layanan realisasi pemda, opd, dan individu. Role `super_admin` hanya dapat mengakses seluruh endpoint grup pemda dan opd, serta endpoint `GET` pada grup individu untuk resource renaksi, rekin, sasaran_individu, renja_target_individu, dan renja_pagu_individu. Role `admin_opd` hanya dapat mengakses seluruh endpoint grup opd, serta endpoint `GET` pada grup individu untuk resource yang sama. Role `level_1` hanya dapat mengakses endpoint `GET` pada `tujuan_opd`, `sasaran_opd`, dan `renaksi_opd`, endpoint sinkronisasi penetapan pada `tujuan_opd` dan `sasaran_opd`, endpoint `GET` pada `renja_target_individu` dan `renja_pagu_individu`, serta seluruh endpoint pada `renaksi`, `rekin`, dan `sasaran_individu`. Role `level_2` dan `level_3` hanya dapat mengakses endpoint `GET` pada `tujuan_opd`, `sasaran_opd`, dan `renaksi_opd`, endpoint sinkronisasi penetapan pada `tujuan_opd` dan `sasaran_opd`, serta seluruh endpoint pada seluruh service individu. Role `level_4` hanya dapat mengakses endpoint `GET` pada `tujuan_opd`, `sasaran_opd`, dan `renaksi_opd`, endpoint sinkronisasi penetapan pada `tujuan_opd` dan `sasaran_opd`, serta seluruh endpoint pada `renaksi`, `rekin`, dan `sasaran_individu`, namun tidak dapat mengakses semua endpoint `renja_target_individu` dan `renja_pagu_individu`.")
                        .version("v1"))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }

    @Bean
    GroupedOpenApi pemdaApiGroup() {
        return GroupedOpenApi.builder()
                .group("pemda")
                .pathsToMatch(
                        "/tujuans/**", 
                        "/sasarans/**", 
                        "/ikus/**",
                        "/pemda/**")
                .build();
    }

    @Bean
    GroupedOpenApi opdApiGroup() {
        return GroupedOpenApi.builder()
                .group("opd")
                .pathsToMatch(
                        "/tujuan_opd/**",
                        "/sasaran_opd/**",
                        "/iku_opd/**",
                        "/renaksi_opd/**",
                        "/renja_opd/**",
                        "/opd/**")
                .build();
    }

    @Bean
    GroupedOpenApi pegawaiApiGroup() {
        return GroupedOpenApi.builder()
                .group("pegawai")
                .pathsToMatch("/pegawai/**")
                .build();
    }

    @Bean
    GroupedOpenApi individuApiGroup() {
        return GroupedOpenApi.builder()
                .group("individu")
                .pathsToMatch(
                        "/rekin/**",
                        "/renja_individu/**",
                        "/renaksi_individu/**")
                .build();
    }

    @Bean
    GroupedOpenApi laporanRbApiGroup() {
        return GroupedOpenApi.builder()
                .group("laporan_rb")
                .pathsToMatch("/laporanrbgeneral/**", "/laporanrbtematik/**")
                .build();
    }

    @Bean
    GroupedOpenApi monitoringApiGroup() {
        return GroupedOpenApi.builder()
                .group("monitoring")
                .pathsToMatch("/actuator/**")
                .build();
    }

    @Bean
    GlobalOpenApiCustomizer monitoringTagCustomizer() {
        return openAPI -> {
            if (openAPI.getTags() == null
                    || openAPI.getTags().stream().noneMatch(tag -> "Monitoring".equals(tag.getName()))) {
                openAPI.addTagsItem(new Tag()
                        .name("Monitoring")
                        .description("Endpoint monitoring aplikasi."));
            }

            if (openAPI.getPaths() == null) {
                return;
            }

            openAPI.getPaths().entrySet().stream()
                    .filter(entry -> entry.getKey().startsWith("/actuator/"))
                    .map(entry -> entry.getValue())
                    .flatMap(this::operations)
                    .forEach(operation -> operation.setTags(List.of("Monitoring")));
        };
    }

    private Stream<Operation> operations(PathItem pathItem) {
        return Stream.of(
                pathItem.getGet(),
                pathItem.getPut(),
                pathItem.getPost(),
                pathItem.getDelete(),
                pathItem.getOptions(),
                pathItem.getHead(),
                pathItem.getPatch(),
                pathItem.getTrace())
                .filter(operation -> operation != null);
    }
}
