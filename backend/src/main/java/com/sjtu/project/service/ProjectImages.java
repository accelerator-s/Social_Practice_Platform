package com.sjtu.project.service;

import com.sjtu.project.dto.ProjectImage;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

// 从项目正文 Markdown 里抽取图片（![alt](src)），作为首页展示可选图池。
// id 按出现顺序生成（img-1、img-2……），管理员选图存的是这个 id。
@Component
public class ProjectImages {

    private static final Pattern IMAGE = Pattern.compile("!\\[([^\\]]*)]\\(([^)\\s]+)(?:\\s+\"[^\"]*\")?\\)");

    public List<ProjectImage> list(String contentMarkdown) {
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

    public String srcOf(String contentMarkdown, String imageId) {
        if (imageId == null || imageId.isBlank()) return null;
        return list(contentMarkdown).stream()
            .filter(img -> img.id().equals(imageId))
            .map(ProjectImage::src)
            .findFirst()
            .orElse(null);
    }
}
