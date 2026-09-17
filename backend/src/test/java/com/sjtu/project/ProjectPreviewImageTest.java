package com.sjtu.project;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.sjtu.project.domain.Project;
import com.sjtu.project.domain.ProjectImageAsset;
import com.sjtu.project.repository.ProjectImageAssetRepository;
import com.sjtu.project.service.ProjectImages;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProjectPreviewImageTest {
    private final ProjectImageAssetRepository assets = mock(ProjectImageAssetRepository.class);
    private final ProjectImages images = new ProjectImages(assets);

    @Test
    void selectedMaterialIsUsedBeforeCover() {
        Project project = new Project();
        project.setCover("/uploads/cover.jpg");
        project.setContentMarkdown("![走访](/uploads/visit.jpg)");
        project.setDisplayImageId("img-1");
        assertThat(images.previewOf(project)).isEqualTo("/uploads/visit.jpg");
    }

    @Test
    void coverIsUsedWhenNoMaterialWasSelected() {
        Project project = new Project();
        project.setCover("/uploads/cover.jpg");
        project.setContentMarkdown("![走访](/uploads/visit.jpg)");
        assertThat(images.previewOf(project)).isEqualTo("/uploads/cover.jpg");
    }

    @Test
    void projectWithoutCoverUsesItsMarkdownImage() {
        Project project = new Project();
        project.setContentMarkdown("![走访](/uploads/visit.jpg)");
        assertThat(images.previewOf(project)).isEqualTo("/uploads/visit.jpg");
    }

    @Test
    void uploadedMaterialCanBeUsedWithoutMarkdownReference() {
        ProjectImageAsset asset = new ProjectImageAsset();
        asset.setUrl("/uploads/material.jpg");
        when(assets.findByProjectIdOrderByCreatedAtAscIdAsc(null)).thenReturn(List.of(asset));
        assertThat(images.previewOf(new Project())).isEqualTo("/uploads/material.jpg");
    }

    @Test
    void missingMaterialHasNoSyntheticImage() {
        assertThat(images.previewOf(new Project())).isNull();
    }
}
