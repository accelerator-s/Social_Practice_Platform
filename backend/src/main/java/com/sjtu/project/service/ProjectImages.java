package com.sjtu.project.service;

import com.sjtu.project.dto.ProjectImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

// 从项目详情内容里抽取图片块（block-image），作为首页展示可选图池。
// id 按内容顺序生成（img-1、img-2……），管理员选图存的是这个 id。
@Component
public class ProjectImages {

    private final ProjectJson json;

    public ProjectImages(ProjectJson json) {
        this.json = json;
    }

    public List<ProjectImage> list(String contentJson) {
        List<ProjectImage> images = new ArrayList<>();
        int index = 0;
        for (Object block : json.readObjectList(contentJson)) {
            if (!(block instanceof Map<?, ?> map)) continue;
            if (!"block-image".equals(map.get("type"))) continue;
            Object url = map.get("url");
            if (url == null) continue;
            index++;
            images.add(new ProjectImage("img-" + index, label(map, index), String.valueOf(url)));
        }
        return images;
    }

    public String srcOf(String contentJson, String imageId) {
        if (imageId == null || imageId.isBlank()) return null;
        return list(contentJson).stream()
            .filter(img -> img.id().equals(imageId))
            .map(ProjectImage::src)
            .findFirst()
            .orElse(null);
    }

    private String label(Map<?, ?> block, int index) {
        Object heading = block.get("heading");
        if (heading != null && !String.valueOf(heading).isBlank()) return String.valueOf(heading);
        return "\u56fe\u7247 " + index;
    }
}
