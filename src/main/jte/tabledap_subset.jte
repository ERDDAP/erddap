@import gov.noaa.pfel.erddap.jte.SubsetVariableRow
@import gov.noaa.pfel.erddap.jte.SubsetViewOption
@import gov.noaa.pfel.erddap.jte.TemplateHelper
@import gov.noaa.pfel.erddap.jte.YouAreHere
@import gov.noaa.pfel.erddap.util.EDMessages.Message
@import jakarta.servlet.http.HttpServletRequest
@import java.util.List

@param String tErddapUrl = ""
@param int language = 0
@param YouAreHere youAreHere
@param String endOfRequest = ""
@param String loggedInAs = ""
@param HttpServletRequest request = null
@param String pageTitle = ""
@param String rssHref = ""
@param String rssTitle = ""

@param String datasetID = ""
@param String imageDirUrl = ""
@param String datasetInfoHtml = ""
@param boolean noDataReset = false
@param String noDataMessage = ""
@param String resetFormMessage = ""
@param String subsetUrl = ""
@param String matchingRowsText = ""
@param List<SubsetVariableRow> variableRows = List.of()
@param List<SubsetViewOption> viewOptions = List.of()
@param List<String> intOptions = List.of("0", "10", "100", "1000", "10000", "100000")
@param String percentEncodeJs = ""
@param String mySubmitScript = ""
@param String lastPName = ""

@param boolean distinctMapIsPossible = false
@param boolean distinctMapChecked = false
@param String distinctMapTitle = ""
@param String distinctMapTooltipHtml = ""
@param String distinctMapRefineHref = ""
@param boolean lonAndLatSpecified = false
@param String distinctMapResetHref = ""
@param String distinctMapResetText = ""
@param String distinctMapClickHref = ""
@param String distinctMapImgSrc = ""
@param int imageWidth = 480
@param int imageHeight = 480
@param String distinctMapUncheckedText = ""

@param boolean relatedMapIsPossible = false
@param boolean relatedMapChecked = false
@param String relatedMapTitle = ""
@param String relatedMapTooltipHtml = ""
@param String relatedMapRefineHref = ""
@param boolean allData = true
@param String relatedMapAllDataText = ""
@param String relatedMapImgSrc = ""
@param String relatedMapUncheckedText = ""

@param String distinctDataCountsTitle = ""
@param String distinctDataCountsTooltipHtml = ""
@param boolean distinctDataCountsActive = false
@param String distinctDataCountsRefineHref = ""
@param String distinctDataCountsWhenText = ""
@param String distinctDataCountsTableHtml = ""
@param String distinctDataCountsTotalText = ""
@param String distinctDataCountsError = ""
@param String distinctDataCountsInactiveText = ""

@param String distinctDataTitle = ""
@param String distinctDataTooltipHtml = ""
@param String distinctDataDasHref = ""
@param String distinctDataRefineHref = ""
@param String distinctDataTableHtml = ""
@param String distinctDataRowCountText = ""
@param String distinctDataWarningText = ""
@param boolean distinctDataAllShown = true
@param String distinctDataChangeShowingText = ""

@param String relatedDataCountsTitle = ""
@param String relatedDataCountsTooltipHtml = ""
@param boolean relatedDataCountsActive = false
@param String relatedDataCountsRefineHref = ""
@param String relatedDataCountsWhenText = ""
@param String relatedDataCountsTableHtml = ""
@param String relatedDataCountsTotalText = ""
@param String relatedDataCountsError = ""
@param String relatedDataCountsInactiveText = ""

@param String relatedDataTitle = ""
@param String relatedDataTooltipHtml = ""
@param String relatedDataDasHref = ""
@param String relatedDataRefineHref = ""
@param boolean relatedDataActive = false
@param String relatedDataAllDataText = ""
@param String relatedDataTableHtml = ""
@param String relatedDataRowCountText = ""
@param String relatedDataWarningText = ""
@param boolean relatedDataAllShown = true
@param String relatedDataChangeShowingText = ""
@param String relatedDataError = ""
@param String relatedDataInactiveText = ""
@param String subsetWarnText = ""

@template.layout.main(
    tErddapUrl = tErddapUrl,
    language = language,
    youAreHere = youAreHere,
    endOfRequest = endOfRequest,
    loggedInAs = loggedInAs,
    request = request,
    pageTitle = pageTitle,
    extraHead = @`
@if(!rssHref.isEmpty())
  <link rel="alternate" type="application/rss+xml" href="${rssHref}" title="${rssTitle}">
@endif
`,
    content = @`
!{
    String prevTip = TemplateHelper.escapeTooltipForTip(
        TemplateHelper.getMessage(Message.SELECT_PREVIOUS, language));
    String nextTip = TemplateHelper.escapeTooltipForTip(
        TemplateHelper.getMessage(Message.SELECT_NEXT, language));
}
<div class="standard_width">
$unsafe{datasetInfoHtml}
@template.components.noscript()

@if(noDataReset)
<span class="warningColor">${noDataMessage} ${resetFormMessage}</span>
@endif

<form id="f1" name="f1" method="GET" action="${subsetUrl}">
<p><strong>${TemplateHelper.getMessage(Message.SUBSET_SELECT, language)}:</strong>
&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;<span class="subduedColor">(${matchingRowsText})</span>
  <br>${TemplateHelper.getMessage(Message.SUBSET_INSTRUCTIONS, language)}</p>
<table class="compact nowrap">
@for(SubsetVariableRow row : variableRows)
<tr>
  <td>&nbsp;&nbsp;&nbsp;&nbsp;${row.getName()}
$unsafe{row.getTooltipHtml()}  </td>
  <td>
  @if(row.isLastP())
  <table class="compact nowrap">
  <tr>
  <td>
  @endif
  &nbsp;=
  <select name="${row.getName()}" size="1" onchange="mySubmit('${row.getName()}');">
    @for(int oi = 0; oi < row.getOptions().size(); oi++)
      <option value="${row.getOptions().get(oi)}" selected="${oi == row.getSelectedIndex()}">${row.getOptions().get(oi)}</option>
    @endfor
  </select>
  @if(row.isLastP())
      </td>
      <td>
<img class="B" src="${imageDirUrl}minus.gif"
  title="" onmouseover="Tip('${prevTip}');" onmouseout="UnTip();"
  alt="-" onmouseup="
   var sel=document.f1.${row.getName()};
   if (sel.selectedIndex>1) {
    sel.selectedIndex--;
    mySubmit('${row.getName()}');
   }">
      </td>
      <td>
<img class="B" src="${imageDirUrl}plus.gif"
  title="" onmouseover="Tip('${nextTip}');" onmouseout="UnTip();"
  alt="+" onmouseup="
   var sel=document.f1.${row.getName()};
   if (sel.selectedIndex<sel.length-1) {
    sel.selectedIndex++;
    mySubmit('${row.getName()}');
   }">
      </td>
      <td>@if(!row.getUnits().isEmpty())&nbsp;<span class="subduedColor">${row.getUnits()}</span>&nbsp;@endif</td>
    </tr>
    </table>
    <input type="hidden" name="last" value="${row.getName()}">
  @else
    @if(!row.getUnits().isEmpty())&nbsp;<span class="subduedColor">${row.getUnits()}</span>&nbsp;@endif
  @endif
      </td>
  @if(row.getSelectedIndex() == 0 || row.isLastP())
  <td>&nbsp;<span class="subduedColor">${row.getOptionCount()} @if(row.getOptionCount() == 1)${TemplateHelper.getMessage(Message.SUBSET_OPTION, language)}: ${row.getSingleOption()}@else${TemplateHelper.getMessage(Message.SUBSET_OPTIONS, language)}@endif</span></td>
  @endif
</tr>
@endfor
</table>

<p><a class="selfLink" id="View" href="#View" rel="bookmark"><strong>${TemplateHelper.getMessage(Message.SUBSET_VIEW, language)}:</strong></a>
@for(SubsetViewOption view : viewOptions)
  @if(view.isVisible())
    @if(view.isCheckbox())
&nbsp;&nbsp;&nbsp;
<span class="N"><label><input type="checkbox" name="${view.getParam()}" value="true" checked="${view.isChecked()}" onclick="mySubmit(null);">&nbsp;${view.getTitle()}</label>$unsafe{view.getTooltipHtml()}</span>
    @else
&nbsp;&nbsp;&nbsp;
${view.getTitle()}&nbsp;<select name="${view.getParam()}" size="1" onchange="mySubmit(null);">
  @for(String opt : intOptions)
    <option value="${opt}" selected="${opt.equals(String.valueOf(view.getSelectedValue()))}">${opt}</option>
  @endfor
</select>$unsafe{view.getTooltipHtml()}
    @endif
  @endif
@endfor
</p>

$unsafe{percentEncodeJs}
<script>
$unsafe{mySubmitScript}
</script>
</form>

@if(!lastPName.isEmpty())
<script>document.f1.${lastPName}.focus();</script>
@endif

@if(distinctMapIsPossible)
&nbsp;<hr>
<a class="selfLink" id="DistinctMap" href="#DistinctMap" rel="bookmark"><strong>${distinctMapTitle}</strong></a>
$unsafe{distinctMapTooltipHtml}&nbsp;&nbsp;(<a href="${distinctMapRefineHref}">${TemplateHelper.getMessage(Message.SUBSET_REFINE_MAP_DOWNLOAD, language)}</a>)
<br>@if(distinctMapChecked)
  @if(lonAndLatSpecified)
(<a href="${distinctMapResetHref}">${distinctMapResetText}</a>)
  @else
${TemplateHelper.getMessage(Message.SUBSET_CLICK_RESET_CLOSEST, language)}
  @endif
<br><a href="${distinctMapClickHref}"><img ismap width="${imageWidth}" height="${imageHeight}" alt="${distinctMapTitle}" src="${distinctMapImgSrc}">
</a>
@else
<p><span class="subduedColor">$unsafe{distinctMapUncheckedText}</span></p>
@endif
@endif

@if(relatedMapIsPossible)
&nbsp;<hr>
<a class="selfLink" id="RelatedMap" href="#RelatedMap" rel="bookmark"><strong>${relatedMapTitle}</strong></a>
$unsafe{relatedMapTooltipHtml}&nbsp;&nbsp;(<a href="${relatedMapRefineHref}">${TemplateHelper.getMessage(Message.SUBSET_REFINE_MAP_DOWNLOAD, language)}</a>)
@if(relatedMapChecked)
  @if(allData)
<p><span class="subduedColor">${relatedMapAllDataText}</span></p>
  @else
<br><img width="${imageWidth}" height="${imageHeight}" alt="${TemplateHelper.getMessage(Message.PATIENT_YOUR_GRAPH, language)}" src="${relatedMapImgSrc}">
  @endif
@else
<p><span class="subduedColor">$unsafe{relatedMapUncheckedText}</span></p>
$unsafe{subsetWarnText}
@endif
@endif

<br>&nbsp;<hr>
<p><a class="selfLink" id="DistinctDataCounts" href="#DistinctDataCounts" rel="bookmark"><strong>${distinctDataCountsTitle}</strong></a>
$unsafe{distinctDataCountsTooltipHtml}@if(distinctDataCountsActive)&nbsp;&nbsp;(<a href="${distinctDataCountsRefineHref}">${TemplateHelper.getMessage(Message.SUBSET_REFINE_SUBSET_DOWNLOAD, language)}</a>)@endif</p>
@if(distinctDataCountsActive)
@if(!distinctDataCountsError.isEmpty())
<pre>${distinctDataCountsError}</pre>
@else
<br>$unsafe{distinctDataCountsWhenText}
$unsafe{distinctDataCountsTableHtml}
<p>${distinctDataCountsTotalText}</p>
@endif
@else
<p><span class="subduedColor">$unsafe{distinctDataCountsInactiveText}</span></p>
@endif

<br>&nbsp;<hr>
<p><a class="selfLink" id="DistinctData" href="#DistinctData" rel="bookmark"><strong>${distinctDataTitle}</strong></a>
$unsafe{distinctDataTooltipHtml}&nbsp;&nbsp;(<a href="${distinctDataDasHref}">${TemplateHelper.getMessage(Message.SUBSET_METADATA, language)}</a>)
&nbsp;&nbsp;
(<a href="${distinctDataRefineHref}">${TemplateHelper.getMessage(Message.SUBSET_REFINE_SUBSET_DOWNLOAD, language)}</a>)</p>
$unsafe{distinctDataTableHtml}
<p>${distinctDataRowCountText}
@if(!distinctDataAllShown)
<br><span class="warningColor">${distinctDataWarningText}</span>
@else
${TemplateHelper.getMessage(Message.SUBSET_SHOWING_ALL_ROWS, language)}
@endif
<br>$unsafe{distinctDataChangeShowingText}</p>

<br>&nbsp;<hr>
<p><a class="selfLink" id="RelatedDataCounts" href="#RelatedDataCounts" rel="bookmark"><strong>${relatedDataCountsTitle}</strong></a>
$unsafe{relatedDataCountsTooltipHtml}@if(relatedDataCountsActive)&nbsp;&nbsp;(<a href="${relatedDataCountsRefineHref}">${TemplateHelper.getMessage(Message.SUBSET_REFINE_SUBSET_DOWNLOAD, language)}</a>)@endif</p>
@if(relatedDataCountsActive)
@if(!relatedDataCountsError.isEmpty())
<pre>${relatedDataCountsError}</pre>
@else
<br>$unsafe{relatedDataCountsWhenText}
$unsafe{relatedDataCountsTableHtml}
<p>${relatedDataCountsTotalText}</p>
@endif
@else
<p><span class="subduedColor">$unsafe{relatedDataCountsInactiveText}</span></p>
$unsafe{subsetWarnText}
@endif

<br>&nbsp;<hr>
<p><a class="selfLink" id="RelatedData" href="#RelatedData" rel="bookmark"><strong>${relatedDataTitle}</strong></a>
$unsafe{relatedDataTooltipHtml}&nbsp;&nbsp;(<a href="${relatedDataDasHref}">${TemplateHelper.getMessage(Message.SUBSET_METADATA, language)}</a>)
&nbsp;&nbsp;
(<a href="${relatedDataRefineHref}">${TemplateHelper.getMessage(Message.SUBSET_REFINE_SUBSET_DOWNLOAD, language)}</a>)</p>
@if(relatedDataActive)
  @if(allData)
<p><span class="subduedColor">${relatedDataAllDataText}</span></p>
  @elseif(!relatedDataError.isEmpty())
<pre>${relatedDataError}</pre>
  @else
$unsafe{relatedDataTableHtml}
<p>${relatedDataRowCountText}
@if(!relatedDataAllShown)
<br><span class="warningColor">${relatedDataWarningText}</span>
@else
${TemplateHelper.getMessage(Message.SUBSET_SHOWING_ALL_ROWS, language)}
@endif
<br>$unsafe{relatedDataChangeShowingText}</p>
  @endif
@else
<p><span class="subduedColor">$unsafe{relatedDataInactiveText}</span></p>
$unsafe{subsetWarnText}
@endif
</div>
`
)
