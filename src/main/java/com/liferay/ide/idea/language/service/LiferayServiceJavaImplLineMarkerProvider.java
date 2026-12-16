/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.ide.idea.language.service;

import com.intellij.codeInsight.daemon.RelatedItemLineMarkerInfo;
import com.intellij.codeInsight.daemon.RelatedItemLineMarkerProvider;
import com.intellij.codeInsight.navigation.NavigationGutterIconBuilder;
import com.intellij.icons.AllIcons;
import com.intellij.psi.PsiClass;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiIdentifier;
import com.intellij.psi.PsiJavaFile;
import com.intellij.psi.xml.XmlFile;
import com.intellij.psi.xml.XmlTag;

import com.liferay.ide.idea.util.IntellijUtil;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

import org.jetbrains.annotations.NotNull;

/**
 * @author Dominik Marks
 */
public class LiferayServiceJavaImplLineMarkerProvider extends RelatedItemLineMarkerProvider {

	@Override
	public void collectNavigationMarkers(
		@NotNull List<? extends PsiElement> elements, @NotNull Collection<? super RelatedItemLineMarkerInfo<?>> result,
		boolean forNavigation) {

		elements.stream(
		).forEach(
			psiElement -> {
				if ((psiElement instanceof PsiIdentifier) && (psiElement.getParent() instanceof PsiClass)) {
					PsiClass psiClass = (PsiClass)psiElement.getParent();

					String name = psiClass.getName();
					PsiJavaFile psiJavaFile = (PsiJavaFile)psiClass.getContainingFile();

					if ((psiJavaFile != null) && (name != null)) {
						String packageName = psiJavaFile.getPackageName();

						if (name.endsWith("Impl") && packageName.endsWith(".model.impl")) {
							String targetName = name.substring(0, name.length() - 4);
							String targetPackage = packageName.substring(0, packageName.length() - 11);

							Collection<PsiElement> targetPsiElements = new ArrayList<>();

							PsiFile[] psiFiles = IntellijUtil.getProjectPsiFilesByName(
								psiElement.getProject(), "service.xml");

							for (PsiFile psiFile : psiFiles) {
								if (!(psiFile instanceof XmlFile)) {
									continue;
								}

								XmlFile xmlFile = (XmlFile)psiFile;

								if (!xmlFile.isValid()) {
									continue;
								}

								XmlTag rootXmlTag = xmlFile.getRootTag();

								if (rootXmlTag == null) {
									continue;
								}

								if (!Objects.equals(rootXmlTag.getLocalName(), "service-builder")) {
									continue;
								}

								String packagePath = rootXmlTag.getAttributeValue("package-path");

								if (!targetPackage.equals(packagePath)) {
									continue;
								}

								XmlTag[] xmlTags = rootXmlTag.findSubTags("entity");

								for (XmlTag xmlTag : xmlTags) {
									String entityName = xmlTag.getAttributeValue("name");

									if (!targetName.equals(entityName)) {
										continue;
									}

									targetPsiElements.add(xmlTag);
								}
							}

							if (!targetPsiElements.isEmpty()) {
								NavigationGutterIconBuilder<PsiElement> builder = NavigationGutterIconBuilder.create(
									AllIcons.Gutter.ImplementingMethod);

								builder.setTargets(targetPsiElements);
								builder.setTooltipText("Navigate to Declaration");

								result.add(builder.createLineMarkerInfo(psiElement));
							}
						}
					}
				}
			}
		);
	}

}