/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.localize.ClassLocalizable;
import org.openmarkov.core.localize.Localizable;
import org.openmarkov.core.stringformat.LocalizationFormatter;

import java.util.Locale;
import java.util.Objects;

/**
 * A criterion in which utilities are measured, such as cost or effectiveness: its name, its unit of measure, and the
 * scales, role and discount that the analyses apply to it.
 *
 * @author jperez
 */
public class Criterion implements Cloneable, ClassLocalizable {

	/**
	 * Constant with the default criterion of a ProbNet
	 */
	private static final String defaultCriterion = "---";
	/**
	 * Constant with the default unit of a criterion
	 */
	private static final String defaultUnit = "---";
	/**
	 * Name of the criterion
	 */
	private String criterionName;
	/**
	 * Units of measure
	 */
	private String criterionUnit;
	/**
     * In the unicriteria analysis, the scale used for unicriterization
	 */
    private double unicriterizationScale;
	/**
	 * In the cost-effectiveness analysis, the scale of this criterion
	 */
	private double ceScale;
	/**
	 * In the cost-effectiveness, specifies if the criterion acts as a cost or as effectiveness
	 */
	private CECriterion ceCriterion;
    
    /**
	 * In temporal evolution analysis, the rate of discount of the criterion
	 */
	private double discount;
	/**
	 * In temporal evolution analysis, the measure units for the discount of the criterion
	 */
	private CycleLength.DiscountUnit discountUnit;

    /**
     * String that conforms the global criterion obtained during the unicriterization process
     */
    public static final String C_GLOBALCRITERION = "***Global utility***";
	/**
	 * Creates a criterion with both scales equal to 1 and a yearly discount of 0. It acts as
	 * {@code Effectiveness} in cost-effectiveness analysis if that is its name, as {@link #sameName} compares
	 * names, and as {@code Cost} otherwise.
	 *
	 * @param criterionName Name of the criterion
	 * @param criterionUnit Units of measure
	 */
	public Criterion(String criterionName, String criterionUnit) {
		this.criterionName = criterionName;
		this.criterionUnit = criterionUnit;
		this.discount = 0;
        this.unicriterizationScale = 1;
		this.ceScale = 1;
		this.discountUnit = CycleLength.DiscountUnit.YEAR;
		this.ceCriterion = CECriterion.Cost; // Default.
		for (CECriterion ceCriterion : CECriterion.values()) {
			if (sameName(ceCriterion.toString(), criterionName)) {
				this.ceCriterion = ceCriterion;
			}
		}
	}

	/**
	 * Creates a criterion whose unit is the default one, {@code "---"}.
	 *
	 * @param criterionName Name of the criterion
	 */
	public Criterion(String criterionName) {
		this(criterionName, defaultUnit);
	}

	/**
	 * Empty constructor, this creates the default criterion
	 */
	public Criterion() {
		this(defaultCriterion, defaultUnit);
	}

	public Criterion(Criterion criterion) {
		this.criterionName = criterion.criterionName;
		this.criterionUnit = criterion.criterionUnit;
		this.discount = criterion.discount;
        this.unicriterizationScale = criterion.unicriterizationScale;
		this.ceScale = criterion.ceScale;
		this.discountUnit = criterion.discountUnit;
		this.ceCriterion = criterion.ceCriterion;
	}

	public String getCriterionName() {
		return criterionName;
	}

	/** @return whether {@code one} and {@code other} name the same criterion: capitals and outer spaces do not count */
	public static boolean sameName(String one, String other) {
		return Objects.equals(nameKey(one), nameKey(other));
	}

	/** @return {@code name} as {@link #sameName} compares it, or {@code null} for {@code null} */
	public static String nameKey(String name) {
		return name == null ? null : name.trim().toLowerCase(Locale.ROOT);
	}

	/** @return whether this criterion is named {@code name}, as {@link #sameName} compares names */
	public boolean isNamed(String name) {
		return sameName(criterionName, name);
	}

	public void setCriterionName(String criterionName) {
		this.criterionName = criterionName;
	}

	public String getCriterionUnit() {
		return criterionUnit;
	}

	public void setCriterionUnit(String criterionUnit) {
		this.criterionUnit = criterionUnit;
	}
    
    public static String getDefaultCriterion() {
		return defaultCriterion;
    }

    public double getUnicriterizationScale() {
        return unicriterizationScale;
    }

    public void setUnicriterizationScale(double scale) {
        this.unicriterizationScale = scale;
	}

	public double getCeScale() {
		return ceScale;
	}

	public void setCeScale(double ceScale) {
		this.ceScale = ceScale;
	}

	public CECriterion getCECriterion() {
		return ceCriterion;
	}

	public void setCECriterion(CECriterion ce_criterion) {
		this.ceCriterion = ce_criterion;
	}

	public double getDiscount() {
		return discount;
	}

	public void setDiscount(double discount) {
		this.discount = discount;
	}

	public CycleLength.DiscountUnit getDiscountUnit() {
		return this.discountUnit;
	}

	public void setDiscountUnit(CycleLength.DiscountUnit discountUnit) {
		this.discountUnit = discountUnit;
	}

	@Override public String toString() {
        return this.localize();
	}

	/**
	 * Gets a copy of the criterion in a new object
	 *
	 * @return copied criterion
	 */
	@Override public Criterion clone() {
		Criterion criterion = new Criterion(this.criterionName, this.criterionUnit);
		criterion.setCECriterion(this.getCECriterion());
		criterion.setDiscount(this.getDiscount());
        criterion.setUnicriterizationScale(this.getUnicriterizationScale());
		criterion.setCeScale(this.getCeScale());
		criterion.setDiscountUnit(this.getDiscountUnit());
		return criterion;
	}

	/**
	 * Copy the attributes of the new criterion in the current object
	 *
	 * @param newCriterion Criterion to be copied
	 */
	public void copy(Criterion newCriterion) {
		this.ceCriterion = newCriterion.getCECriterion();
		this.criterionName = newCriterion.getCriterionName();
		this.criterionUnit = newCriterion.getCriterionUnit();
		this.discount = newCriterion.getDiscount();
		this.discountUnit = newCriterion.getDiscountUnit();
        this.unicriterizationScale = newCriterion.getUnicriterizationScale();
		this.ceScale = newCriterion.getCeScale();
	}

	/**
	 * Role of a criterion in cost-effectiveness analysis: cost or effectiveness.
	 */
    public enum CECriterion implements Localizable {
        Cost, Effectiveness;
        
        @Override public String toString() {
            return this.name();
        }
        
        @Override public @NotNull String path() {
            return "";
        }
        
        @Override public @NotNull String localize(LocalizationFormatter formatter) {
            return this.toString();
        }
    }

}
