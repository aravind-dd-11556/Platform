package com.platform.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * Base class for all DATA tables.
 * Template: 100 TEXT + 100 BIGINT + standard audit columns.
 */
@MappedSuperclass
@Getter
@Setter
public abstract class BaseDataEntity {

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "entity_id", nullable = false)
    private Long entityId;

    @Column(name = "parent_id")
    private Long parentId;

    // TEXT columns (100) - first 50
    @Column(name = "text_01", length = 1000) private String text01;
    @Column(name = "text_02", length = 1000) private String text02;
    @Column(name = "text_03", length = 1000) private String text03;
    @Column(name = "text_04", length = 1000) private String text04;
    @Column(name = "text_05", length = 1000) private String text05;
    @Column(name = "text_06", length = 1000) private String text06;
    @Column(name = "text_07", length = 1000) private String text07;
    @Column(name = "text_08", length = 1000) private String text08;
    @Column(name = "text_09", length = 1000) private String text09;
    @Column(name = "text_10", length = 1000) private String text10;
    @Column(name = "text_11", length = 1000) private String text11;
    @Column(name = "text_12", length = 1000) private String text12;
    @Column(name = "text_13", length = 1000) private String text13;
    @Column(name = "text_14", length = 1000) private String text14;
    @Column(name = "text_15", length = 1000) private String text15;
    @Column(name = "text_16", length = 1000) private String text16;
    @Column(name = "text_17", length = 1000) private String text17;
    @Column(name = "text_18", length = 1000) private String text18;
    @Column(name = "text_19", length = 1000) private String text19;
    @Column(name = "text_20", length = 1000) private String text20;
    @Column(name = "text_21", length = 1000) private String text21;
    @Column(name = "text_22", length = 1000) private String text22;
    @Column(name = "text_23", length = 1000) private String text23;
    @Column(name = "text_24", length = 1000) private String text24;
    @Column(name = "text_25", length = 1000) private String text25;
    @Column(name = "text_26", length = 1000) private String text26;
    @Column(name = "text_27", length = 1000) private String text27;
    @Column(name = "text_28", length = 1000) private String text28;
    @Column(name = "text_29", length = 1000) private String text29;
    @Column(name = "text_30", length = 1000) private String text30;
    @Column(name = "text_31", length = 1000) private String text31;
    @Column(name = "text_32", length = 1000) private String text32;
    @Column(name = "text_33", length = 1000) private String text33;
    @Column(name = "text_34", length = 1000) private String text34;
    @Column(name = "text_35", length = 1000) private String text35;
    @Column(name = "text_36", length = 1000) private String text36;
    @Column(name = "text_37", length = 1000) private String text37;
    @Column(name = "text_38", length = 1000) private String text38;
    @Column(name = "text_39", length = 1000) private String text39;
    @Column(name = "text_40", length = 1000) private String text40;
    @Column(name = "text_41", length = 1000) private String text41;
    @Column(name = "text_42", length = 1000) private String text42;
    @Column(name = "text_43", length = 1000) private String text43;
    @Column(name = "text_44", length = 1000) private String text44;
    @Column(name = "text_45", length = 1000) private String text45;
    @Column(name = "text_46", length = 1000) private String text46;
    @Column(name = "text_47", length = 1000) private String text47;
    @Column(name = "text_48", length = 1000) private String text48;
    @Column(name = "text_49", length = 1000) private String text49;
    @Column(name = "text_50", length = 1000) private String text50;

    // TEXT columns 51-100
    @Column(name = "text_51", length = 1000) private String text51;
    @Column(name = "text_52", length = 1000) private String text52;
    @Column(name = "text_53", length = 1000) private String text53;
    @Column(name = "text_54", length = 1000) private String text54;
    @Column(name = "text_55", length = 1000) private String text55;
    @Column(name = "text_56", length = 1000) private String text56;
    @Column(name = "text_57", length = 1000) private String text57;
    @Column(name = "text_58", length = 1000) private String text58;
    @Column(name = "text_59", length = 1000) private String text59;
    @Column(name = "text_60", length = 1000) private String text60;
    @Column(name = "text_61", length = 1000) private String text61;
    @Column(name = "text_62", length = 1000) private String text62;
    @Column(name = "text_63", length = 1000) private String text63;
    @Column(name = "text_64", length = 1000) private String text64;
    @Column(name = "text_65", length = 1000) private String text65;
    @Column(name = "text_66", length = 1000) private String text66;
    @Column(name = "text_67", length = 1000) private String text67;
    @Column(name = "text_68", length = 1000) private String text68;
    @Column(name = "text_69", length = 1000) private String text69;
    @Column(name = "text_70", length = 1000) private String text70;
    @Column(name = "text_71", length = 1000) private String text71;
    @Column(name = "text_72", length = 1000) private String text72;
    @Column(name = "text_73", length = 1000) private String text73;
    @Column(name = "text_74", length = 1000) private String text74;
    @Column(name = "text_75", length = 1000) private String text75;
    @Column(name = "text_76", length = 1000) private String text76;
    @Column(name = "text_77", length = 1000) private String text77;
    @Column(name = "text_78", length = 1000) private String text78;
    @Column(name = "text_79", length = 1000) private String text79;
    @Column(name = "text_80", length = 1000) private String text80;
    @Column(name = "text_81", length = 1000) private String text81;
    @Column(name = "text_82", length = 1000) private String text82;
    @Column(name = "text_83", length = 1000) private String text83;
    @Column(name = "text_84", length = 1000) private String text84;
    @Column(name = "text_85", length = 1000) private String text85;
    @Column(name = "text_86", length = 1000) private String text86;
    @Column(name = "text_87", length = 1000) private String text87;
    @Column(name = "text_88", length = 1000) private String text88;
    @Column(name = "text_89", length = 1000) private String text89;
    @Column(name = "text_90", length = 1000) private String text90;
    @Column(name = "text_91", length = 1000) private String text91;
    @Column(name = "text_92", length = 1000) private String text92;
    @Column(name = "text_93", length = 1000) private String text93;
    @Column(name = "text_94", length = 1000) private String text94;
    @Column(name = "text_95", length = 1000) private String text95;
    @Column(name = "text_96", length = 1000) private String text96;
    @Column(name = "text_97", length = 1000) private String text97;
    @Column(name = "text_98", length = 1000) private String text98;
    @Column(name = "text_99", length = 1000) private String text99;
    @Column(name = "text_100", length = 1000) private String text100;

    // BIGINT columns (100) - first 50
    @Column(name = "bigint_01") private Long bigint01;
    @Column(name = "bigint_02") private Long bigint02;
    @Column(name = "bigint_03") private Long bigint03;
    @Column(name = "bigint_04") private Long bigint04;
    @Column(name = "bigint_05") private Long bigint05;
    @Column(name = "bigint_06") private Long bigint06;
    @Column(name = "bigint_07") private Long bigint07;
    @Column(name = "bigint_08") private Long bigint08;
    @Column(name = "bigint_09") private Long bigint09;
    @Column(name = "bigint_10") private Long bigint10;
    @Column(name = "bigint_11") private Long bigint11;
    @Column(name = "bigint_12") private Long bigint12;
    @Column(name = "bigint_13") private Long bigint13;
    @Column(name = "bigint_14") private Long bigint14;
    @Column(name = "bigint_15") private Long bigint15;
    @Column(name = "bigint_16") private Long bigint16;
    @Column(name = "bigint_17") private Long bigint17;
    @Column(name = "bigint_18") private Long bigint18;
    @Column(name = "bigint_19") private Long bigint19;
    @Column(name = "bigint_20") private Long bigint20;
    @Column(name = "bigint_21") private Long bigint21;
    @Column(name = "bigint_22") private Long bigint22;
    @Column(name = "bigint_23") private Long bigint23;
    @Column(name = "bigint_24") private Long bigint24;
    @Column(name = "bigint_25") private Long bigint25;
    @Column(name = "bigint_26") private Long bigint26;
    @Column(name = "bigint_27") private Long bigint27;
    @Column(name = "bigint_28") private Long bigint28;
    @Column(name = "bigint_29") private Long bigint29;
    @Column(name = "bigint_30") private Long bigint30;
    @Column(name = "bigint_31") private Long bigint31;
    @Column(name = "bigint_32") private Long bigint32;
    @Column(name = "bigint_33") private Long bigint33;
    @Column(name = "bigint_34") private Long bigint34;
    @Column(name = "bigint_35") private Long bigint35;
    @Column(name = "bigint_36") private Long bigint36;
    @Column(name = "bigint_37") private Long bigint37;
    @Column(name = "bigint_38") private Long bigint38;
    @Column(name = "bigint_39") private Long bigint39;
    @Column(name = "bigint_40") private Long bigint40;
    @Column(name = "bigint_41") private Long bigint41;
    @Column(name = "bigint_42") private Long bigint42;
    @Column(name = "bigint_43") private Long bigint43;
    @Column(name = "bigint_44") private Long bigint44;
    @Column(name = "bigint_45") private Long bigint45;
    @Column(name = "bigint_46") private Long bigint46;
    @Column(name = "bigint_47") private Long bigint47;
    @Column(name = "bigint_48") private Long bigint48;
    @Column(name = "bigint_49") private Long bigint49;
    @Column(name = "bigint_50") private Long bigint50;

    // BIGINT columns 51-100
    @Column(name = "bigint_51") private Long bigint51;
    @Column(name = "bigint_52") private Long bigint52;
    @Column(name = "bigint_53") private Long bigint53;
    @Column(name = "bigint_54") private Long bigint54;
    @Column(name = "bigint_55") private Long bigint55;
    @Column(name = "bigint_56") private Long bigint56;
    @Column(name = "bigint_57") private Long bigint57;
    @Column(name = "bigint_58") private Long bigint58;
    @Column(name = "bigint_59") private Long bigint59;
    @Column(name = "bigint_60") private Long bigint60;
    @Column(name = "bigint_61") private Long bigint61;
    @Column(name = "bigint_62") private Long bigint62;
    @Column(name = "bigint_63") private Long bigint63;
    @Column(name = "bigint_64") private Long bigint64;
    @Column(name = "bigint_65") private Long bigint65;
    @Column(name = "bigint_66") private Long bigint66;
    @Column(name = "bigint_67") private Long bigint67;
    @Column(name = "bigint_68") private Long bigint68;
    @Column(name = "bigint_69") private Long bigint69;
    @Column(name = "bigint_70") private Long bigint70;
    @Column(name = "bigint_71") private Long bigint71;
    @Column(name = "bigint_72") private Long bigint72;
    @Column(name = "bigint_73") private Long bigint73;
    @Column(name = "bigint_74") private Long bigint74;
    @Column(name = "bigint_75") private Long bigint75;
    @Column(name = "bigint_76") private Long bigint76;
    @Column(name = "bigint_77") private Long bigint77;
    @Column(name = "bigint_78") private Long bigint78;
    @Column(name = "bigint_79") private Long bigint79;
    @Column(name = "bigint_80") private Long bigint80;
    @Column(name = "bigint_81") private Long bigint81;
    @Column(name = "bigint_82") private Long bigint82;
    @Column(name = "bigint_83") private Long bigint83;
    @Column(name = "bigint_84") private Long bigint84;
    @Column(name = "bigint_85") private Long bigint85;
    @Column(name = "bigint_86") private Long bigint86;
    @Column(name = "bigint_87") private Long bigint87;
    @Column(name = "bigint_88") private Long bigint88;
    @Column(name = "bigint_89") private Long bigint89;
    @Column(name = "bigint_90") private Long bigint90;
    @Column(name = "bigint_91") private Long bigint91;
    @Column(name = "bigint_92") private Long bigint92;
    @Column(name = "bigint_93") private Long bigint93;
    @Column(name = "bigint_94") private Long bigint94;
    @Column(name = "bigint_95") private Long bigint95;
    @Column(name = "bigint_96") private Long bigint96;
    @Column(name = "bigint_97") private Long bigint97;
    @Column(name = "bigint_98") private Long bigint98;
    @Column(name = "bigint_99") private Long bigint99;
    @Column(name = "bigint_100") private Long bigint100;

    // Audit columns
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "updated_by")
    private Long updatedBy;

    @Version
    @Column(name = "version", nullable = false)
    private Integer version;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "ACTIVE";

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.version == null) {
            this.version = 1;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
