package com.sjtu.project.service;

import com.sjtu.project.domain.Project;
import com.sjtu.project.domain.ProjectImageAsset;
import com.sjtu.project.dto.ProjectImage;
import com.sjtu.project.repository.ProjectImageAssetRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

// 首页展示可选图池：项目封面 + 正文 Markdown 图片 + 已上传但未在正文引用的图片。
// Markdown 图片仍保留 img-1、img-2…… id，兼容已保存的首页配置。
@Component
public class ProjectImages {

    private static final Pattern IMAGE = Pattern.compile("!\\[([^\\]]*)]\\(([^)\\s]+)(?:\\s+\"[^\"]*\")?\\)");
    private static final String COVER_ID = "cover";
    private static final String UPLOAD_ID_PREFIX = "upload-";

    private final ProjectImageAssetRepository assets;

    public ProjectImages(ProjectImageAssetRepository assets) {
        this.assets = assets;
    }

    public List<ProjectImage> list(Project project) {
        List<ProjectImage> images = new ArrayList<>();
        Set<String> knownSources = new HashSet<>();

        if (project.getCover() != null && !project.getCover().isBlank()) {
            images.add(new ProjectImage(COVER_ID, "项目封面", project.getCover()));
            knownSources.add(project.getCover());
        }

        List<ProjectImage> markdownImages = listMarkdown(project.getContentMarkdown());
        images.addAll(markdownImages);
        markdownImages.forEach(image -> knownSources.add(image.src()));

        for (ProjectImageAsset asset : assets.findByProjectIdOrderByCreatedAtAscIdAsc(project.getId())) {
            if (!knownSources.add(asset.getUrl())) continue;
            String label = asset.getLabel() == null || asset.getLabel().isBlank()
                ? "上传图片"
                : asset.getLabel();
            images.add(new ProjectImage(UPLOAD_ID_PREFIX + asset.getId(), label, asset.getUrl()));
        }
        return images;
    }

    private List<ProjectImage> listMarkdown(String contentMarkdown) {
        List<ProjectImage> images = new ArrayList<>();
        if (contentMarkdown == null || contentMarkdown.isBlank()) return images;
        Matcher matcher = IMAGE.matcher(contentMarkdown);
        int index = 0;
        while (matcher.find()) {
            index++;
            String alt = matcher.group(1);
            String label = alt == null || alt.isBlank() ? "图片 " + index : alt;
            images.add(new ProjectImage("img-" + index, label, matcher.group(2)));
        }
        return images;
    }

    public String previewOf(Project project) {
        String selected = srcOf(project, project.getDisplayImageId());
        if (selected != null && !selected.isBlank()) return selected;
        if (project.getCover() != null && !project.getCover().isBlank()) return project.getCover();
        List<ProjectImage> markdown = listMarkdown(project.getContentMarkdown());
        if (!markdown.isEmpty()) return markdown.getFirst().src();
        return list(project).stream().map(ProjectImage::src).findFirst().orElse(null);
    }

    public String srcOf(Project project, String imageId) {
        if (imageId == null || imageId.isBlank()) return null;
        return list(project).stream()
            .filter(img -> img.id().equals(imageId))
            .map(ProjectImage::src)
            .findFirst()
            .orElse(null);
    }
}
