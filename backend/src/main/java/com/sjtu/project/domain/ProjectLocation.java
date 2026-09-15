package com.sjtu.project.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "project_locations")
public class ProjectLocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(nullable = false)
    private int seq;

    @Column(length = 60)
    private String province;

    private Integer adcode;

    @Column(length = 60)
    private String city;

    @Column(name = "city_adcode")
    private Integer cityAdcode;

    @Column(length = 200)
    private String address;

    // 管理员配置的地点展示图（项目图 src 或上传 URL）。
    @Column(length = 300)
    private String image;

    @Column(nullable = false)
    private double lng;

    @Column(nullable = false)
    private double lat;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    void beforeCreate() {
        createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public int getSeq() { return seq; }
    public void setSeq(int seq) { this.seq = seq; }
    public String getProvince() { return province; }
    public void setProvince(String province) { this.province = province; }
    public Integer getAdcode() { return adcode; }
    public void setAdcode(Integer adcode) { this.adcode = adcode; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public Integer getCityAdcode() { return cityAdcode; }
    public void setCityAdcode(Integer cityAdcode) { this.cityAdcode = cityAdcode; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }
    public double getLng() { return lng; }
    public void setLng(double lng) { this.lng = lng; }
    public double getLat() { return lat; }
    public void setLat(double lat) { this.lat = lat; }
    public Instant getCreatedAt() { return createdAt; }
}
