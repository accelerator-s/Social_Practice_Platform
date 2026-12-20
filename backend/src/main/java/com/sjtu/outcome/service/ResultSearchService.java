package com.sjtu.outcome.service;

import com.sjtu.outcome.domain.OutcomeType;
import com.sjtu.outcome.dto.OutcomeCategoryResponse;
import com.sjtu.outcome.dto.ResultResponse;
import com.sjtu.support.exception.BusinessException;
import java.time.ZoneId;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResultSearchService {
    private final NamedParameterJdbcTemplate jdbc;

    public ResultSearchService(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Page(List<ResultResponse> items, long total, int page, int size) {}

    @Transactional(readOnly = true)
    public Page search(String q, String type, Long projectId, int page, int size, String sort) {
        OutcomeType filter = OutcomeType.fromApi(type);
        if (page < 1 || size < 1 || size > 60 || q.length() > 120 ||
            (filter == null && !"all".equals(type)) || !List.of("newest", "oldest").contains(sort)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_RESULT_QUERY", "请检查查询条件或分页参数");
        }
        var params = new MapSqlParameterSource();
        String from = """
             from outcomes o join projects p on p.id = o.project_id
             left join outcome_categories c on c.id = o.category_id
             where o.review_status = 'APPROVED' and p.review_status = 'APPROVED' and p.listing_status = 'ONLINE'
            """;
        if (filter != null) {
            from += " and o.type = :type";
            params.addValue("type", filter.name());
        }
        if (projectId != null) {
            from += " and p.id = :project";
            params.addValue("project", projectId);
        }
        if (!q.isBlank()) {
            from += """
                 and (locate(lower(:q), lower(o.title)) > 0 or locate(lower(:q), lower(o.description)) > 0
                 or locate(lower(:q), lower(p.name)) > 0 or locate(lower(:q), lower(c.name)) > 0)
                """;
            params.addValue("q", q.trim());
        }
        long total = jdbc.queryForObject("select count(*) " + from, params, Long.class);
        String direction = "oldest".equals(sort) ? " asc" : " desc";
        params.addValue("size", size).addValue("offset", (long) (page - 1) * size);
        String sql = """
            select o.id, o.project_id, o.title, o.type, o.reviewed_at, o.cover, o.url,
                   o.cover_storage_key, o.resource_storage_key, substring(o.description,1,200) as brief,
                   substring(o.content,1,200) as excerpt, substring(o.document_text,1,200) as doc,
                   c.id as category_id, c.name, c.description
            """ + from + " order by o.reviewed_at" + direction + ", o.id" + direction + " limit :size offset :offset";
        List<ResultResponse> items = jdbc.query(sql, params, (r, i) -> {
            String id = r.getString("id");
            String path = "/api/outcomes/" + id;
            String kind = OutcomeType.valueOf(r.getString("type")).apiValue();
            String cover = r.getString("cover_storage_key") == null ? r.getString("cover") : path + "/cover";
            if (cover == null && "image".equals(kind))
                cover = r.getString("resource_storage_key") == null ? r.getString("url") : path + "/resource";
            var category = r.getObject("category_id") == null ? null :
                new OutcomeCategoryResponse(r.getString("category_id"), r.getString("name"), r.getString("description"));
            return new ResultResponse(id, r.getString("project_id"), kind, r.getString("title"), cover, null,
                r.getString("brief"), category, r.getString("excerpt"), r.getString("doc"), null, null, null,
                r.getTimestamp("reviewed_at").toInstant().atZone(ZoneId.of("Asia/Shanghai")).toLocalDate().toString());
        });
        return new Page(items, total, page, size);
    }
}
