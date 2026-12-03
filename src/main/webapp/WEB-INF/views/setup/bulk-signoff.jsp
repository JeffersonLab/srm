<%@page contentType="text/html" pageEncoding="UTF-8" %>
<%@taglib prefix="c" uri="jakarta.tags.core" %>
<%@taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@taglib prefix="s" uri="jlab.tags.smoothness"%>
<%@taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="title" value="Bulk Signoff"/>
<s:setup-page title="${title}">
    <jsp:attribute name="stylesheets">
        <style type="text/css">
            body #s2id_system-select .select2-choices li {
                float: none !important;
            }

            body #s2id_system-select,
            body #s2id_system-select .select2-choices {
                min-height: 200px !important;
            }

            .filter-note {
                display: block;
                font-size: 0.9em;
                color: #666;
                margin-top: 0.25em;
            }

            #comment {
                width: 575px;
                height: 100px;
            }

            .sub-key {
                vertical-align: top;
            }
        </style>
    </jsp:attribute>
    <jsp:attribute name="scripts"> 
        <script type="text/javascript"
                src="${pageContext.request.contextPath}/resources/v${initParam.releaseNumber}/js/bulk-signoff.js"></script>
    </jsp:attribute>
    <jsp:body>
        <section>
            <h2 class="page-header-title"><c:out value="${title}"/></h2> <span id="required-span"
                                                                            style="font-weight: bold;">(<span
                class="required-field"></span> required)</span>
            <form class="filter-form" action="bulk-signoff" method="get">
                <div id="filter-form-panel">
                    <fieldset>
                        <legend>Include</legend>
                        <ul class="key-value-list">
                            <li>
                                <div class="li-key">
                                    <label for="category-select">Category</label>
                                </div>
                                <div class="li-value">
                                    <select id="category-select" name="categoryId">
                                        <option value="">&nbsp;</option>
                                        <c:forEach items="${categoryRoot.children}" var="child">
                                            <t:hierarchical-select-option node="${child}" level="0"
                                                                          parameterName="categoryId"/>
                                        </c:forEach>
                                    </select>
                                </div>
                            </li>
                            <li>
                                <div class="li-key">
                                    <span class="sub-level-symbol">↳</span>
                                </div>
                                <div class="li-value" style="visibility: hidden; height: 210px;">
                                    <div class="sub-table">
                                        <div class="sub-key">
                                            <label class="required-field" for="system-select">System</label>
                                            <div class="default-selection-panel">(<a id="select-all-link"
                                                                                     href="#">All</a> | <a
                                                    id="select-none-link" href="#">None</a>)
                                            </div>
                                        </div>
                                        <div class="sub-value">
                                            <select multiple="multiple" id="system-select" name="systemId">
                                                <c:forEach items="${systemList}" var="system">
                                                    <option value="${system.systemId}"${param.systemId eq system.systemId ? ' selected="selected"' : ''}>
                                                        <c:out value="${system.name}"/></option>
                                                </c:forEach>
                                            </select>
                                        </div>
                                    </div>
                                </div>
                            </li>
                            <li>
                                <div class="li-key">
                                    <label for="group-select">Group</label>
                                </div>
                                <div class="li-value">
                                    <select id="group-select">
                                        <option value="">&nbsp;</option>
                                        <c:forEach items="${groupList}" var="group">
                                            <option value="${group.groupId}"><c:out value="${group.name}"/></option>
                                        </c:forEach>
                                    </select>
                                    <span class="filter-note">Blank for every responsible group; a group lists only its systems</span>
                                </div>
                            </li>
                            <li>
                                <div class="li-key">
                                    <label for="region-select">Region</label>
                                </div>
                                <div class="li-value">
                                    <select multiple="multiple" id="region-select">
                                        <c:forEach items="${regionList}" var="region">
                                            <option value="${region.regionId}"><c:out value="${region.name}"/></option>
                                        </c:forEach>
                                    </select>
                                    <span class="filter-note">None selected for every region</span>
                                </div>
                            </li>
                            <li>
                                <div class="li-key">
                                    <label for="current-status-select">Current Status</label>
                                </div>
                                <div class="li-value">
                                    <select multiple="multiple" id="current-status-select">
                                        <c:forEach items="${currentStatusList}" var="status">
                                            <option value="${status.statusId}"><c:out value="${status.name}"/></option>
                                        </c:forEach>
                                    </select>
                                    <span class="filter-note">Only signoffs with one of these statuses now; none selected for any</span>
                                </div>
                            </li>
                        </ul>
                    </fieldset>
                    <fieldset>
                        <legend>Exclude</legend>
                        <ul class="key-value-list">
                            <li>
                                <div class="li-key">
                                    <label for="exclude-region-select">Region</label>
                                </div>
                                <div class="li-value">
                                    <select multiple="multiple" id="exclude-region-select">
                                        <c:forEach items="${regionList}" var="region">
                                            <option value="${region.regionId}"><c:out value="${region.name}"/></option>
                                        </c:forEach>
                                    </select>
                                </div>
                            </li>
                        </ul>
                    </fieldset>
                    <fieldset>
                        <legend>Signoff</legend>
                        <ul class="key-value-list">
                            <li>
                                <div class="li-key">
                                    <label class="required-field" for="status-select">New Status</label>
                                </div>
                                <div class="li-value">
                                    <select id="status-select">
                                        <option value="">&nbsp;</option>
                                        <c:forEach items="${statusList}" var="status">
                                            <option value="${status.statusId}"><c:out value="${status.name}"/></option>
                                        </c:forEach>
                                    </select>
                                </div>
                            </li>
                            <li>
                                <div class="li-key">
                                    <label class="required-field" for="comment">Comment</label>
                                </div>
                                <div class="li-value">
                                    <textarea id="comment"></textarea>
                                </div>
                            </li>
                        </ul>
                    </fieldset>
                </div>
                <input id="submit-button" type="submit" style="margin-top: 1em;" value="Signoff"/>
            </form>
            <div id="bulk-div"></div>
        </section>
    </jsp:body>
</s:setup-page>