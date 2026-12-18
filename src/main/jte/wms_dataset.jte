@import gov.noaa.pfel.erddap.jte.WmsAxisSelector
@import gov.noaa.pfel.erddap.jte.WmsLegendItem
@import gov.noaa.pfel.erddap.jte.YouAreHere
@import jakarta.servlet.http.HttpServletRequest
@import java.util.List
@param String tErddapUrl
@param int language
@param YouAreHere youAreHere
@param String endOfRequest
@param String loggedInAs
@param HttpServletRequest request
@param String pageTitle = ""
@param String rssHref = ""
@param String rssTitle = ""
@param String datasetID = ""
@param String imageDirUrl = ""
@param String datasetInfoHtml = ""
@param boolean wmsClientActive = true
@param boolean thisWmsClientActive = true
@param String wmsClientDisabledMessage = ""
@param String thisWmsClientDisabledMessage = ""
@param String wmsInstructionsHtml = ""
@param boolean hasNonLatLonAxes = false
@param List<WmsAxisSelector> axisSelectors = List.of()
@param List<WmsLegendItem> legends = List.of()
@param String wmsLongDescriptionHtml = ""
@param String defaultPIppQuery = ""
@param String wmsUrl = ""
@param String capUrl = ""
@param String opaqueExampleUrl = ""
@param String transparentExampleUrl = ""
@param String makeAGraphLabel = "Make A Graph"
@param String externalLinkHtml = ""
@param String leafletScript = ""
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
@if(thisWmsClientActive)
  <link rel="stylesheet" href="${tErddapUrl}/images/leaflet.css">
  <script src="${tErddapUrl}/images/leaflet.js"></script>
@endif
`,
    content = @`
<div class="standard_width">
$unsafe{datasetInfoHtml}
@if(!wmsClientActive)
<p><span class="warningColor">${wmsClientDisabledMessage}</span></p>
@elseif(!thisWmsClientActive)
<p><span class="warningColor">${thisWmsClientDisabledMessage}</span></p>
@else
@template.components.noscript()
<br>$unsafe{wmsInstructionsHtml}
@if(hasNonLatLonAxes)
<form name="f1" action="javascript:void(0);">
<table class="compact">
@for(WmsAxisSelector axis : axisSelectors)
  <tr>
    <td>${axis.getName()}:&nbsp;</td>
    <td>@if(axis.isSingleValue())${axis.getSingleValue()}@else<table class="compact">
<tr>
<td><select name="${axis.getName()}" size="1" onchange="for (key in basemaps) basemaps[key].setParams({${axis.getName()}: this.value});">
@for(int i = 0; i < axis.getOptions().size(); i++)
<option value="${axis.getOptions().get(i)}" selected="${i == axis.getSelectedIndex()}">${axis.getOptions().get(i)}</option>
@endfor
</select></td>
<td class="B"><img class="B" src="${imageDirUrl}arrowLL.gif" title="Select the first item." alt="|&lt;" onmouseup="var sel=f1.${axis.getName()}; sel.selectedIndex=0; sel.onchange();"></td>
@if(axis.isShow1000Buttons())
<td class="B"><img class="B" src="${imageDirUrl}minus1000.gif" title="Jump back 1000 items." alt="-1000" onmouseup="var sel=f1.${axis.getName()}; sel.selectedIndex=Math.max(0,sel.selectedIndex-1000); sel.onchange();"></td>
@endif
@if(axis.isShow100Buttons())
<td class="B"><img class="B" src="${imageDirUrl}minus100.gif" title="Jump back 100 items." alt="-100" onmouseup="var sel=f1.${axis.getName()}; sel.selectedIndex=Math.max(0,sel.selectedIndex-100); sel.onchange();"></td>
@endif
<td class="B"><img class="B" src="${imageDirUrl}minus.gif" title="Select the previous item." alt="-1" onmouseup="var sel=f1.${axis.getName()}; sel.selectedIndex=Math.max(0,sel.selectedIndex-1); sel.onchange();"></td>
<td class="B"><img class="B" src="${imageDirUrl}plus.gif" title="Select the next item." alt="+1" onmouseup="var sel=f1.${axis.getName()}; sel.selectedIndex=Math.min(sel.length-1, sel.selectedIndex+1); sel.onchange();"></td>
@if(axis.isShow100Buttons())
<td class="B"><img class="B" src="${imageDirUrl}plus100.gif" title="Jump forward 100 items." alt="+100" onmouseup="var sel=f1.${axis.getName()}; sel.selectedIndex=Math.min(sel.length-1, sel.selectedIndex+100); sel.onchange();"></td>
@endif
@if(axis.isShow1000Buttons())
<td class="B"><img class="B" src="${imageDirUrl}plus1000.gif" title="Jump forward 1000 items." alt="+1000" onmouseup="var sel=f1.${axis.getName()}; sel.selectedIndex=Math.min(sel.length-1, sel.selectedIndex+1000); sel.onchange();"></td>
@endif
<td class="B"><img class="B" src="${imageDirUrl}arrowRR.gif" title="Select the last item." alt="&gt;|" onmouseup="var sel=f1.${axis.getName()}; sel.selectedIndex=sel.length-1; sel.onchange();"></td>
</tr>
</table>@endif</td>
  </tr>
@endfor
</table>
</form>
@else
&nbsp;(none for this dataset)
<br>
@endif
&nbsp;
<div id="map" style="width:600px; height:400px;"></div>
@for(WmsLegendItem legend : legends)
<p><img src="${legend.getImageUrl()}" alt="The ${legend.getVarName()} legend." title="The ${legend.getVarName()} legend. This colorbar is always relevant for ${legend.getVarName()}, even if the other settings don't match."></p>
@endfor
@endif

<h2><a class="selfLink" id="description" href="#description" rel="bookmark">What</a> is WMS?</h2>
$unsafe{wmsLongDescriptionHtml}
  See the
  <a href="${tErddapUrl}/wms/index.html?${defaultPIppQuery}">list
    of datasets available via WMS</a> at this ERDDAP installation.

<h2>Three Ways to Make Maps with WMS</h2>
<ol>
<li> <strong>In theory, anyone can download, install, and use WMS client software.</strong>
  <br>Some clients are:
    <a href="https://www.esri.com/software/arcgis/">ArcGIS$unsafe{externalLinkHtml}</a> and
    <a href="http://udig.refractions.net//">uDig$unsafe{externalLinkHtml}</a>.
  To make a client work, you would install the software on your computer.
  Then, you would enter the URL of the WMS service into the client.
  For example, in ArcGIS (not yet fully working because it doesn't handle time!), use
  <br>"Arc Catalog : Add Service : Arc Catalog Servers Folder : GIS Servers : Add WMS Server".
  In ERDDAP, this dataset has its own WMS service, which is located at
  <br>${wmsUrl}
  <br>(Some WMS client programs don't want the <strong>?</strong> at the end of that URL.)
  See the
  <a href="${tErddapUrl}/wms/index.html?${defaultPIppQuery}">list
    of datasets available via WMS</a> at this ERDDAP installation.
  <p><strong>In practice,</strong> we haven't found any WMS clients that properly handle dimensions
  other than longitude and latitude (e.g., time), a feature which is specified by the WMS
  specification and which is utilized by most datasets in ERDDAP's WMS servers.
  You may find that using
  <a href="${tErddapUrl}/griddap/${datasetID}.graph">${makeAGraphLabel}</a>
    and selecting the .kml file type (an OGC
  standard) to load images into <a href="https://www.google.com/earth/">Google Earth$unsafe{externalLinkHtml}</a> provides
     a good (non-WMS) map client.
  See the
    <a rel="contents" href="${tErddapUrl}/info/index.html?${defaultPIppQuery}">list
      of datasets with Make A Graph</a> at this ERDDAP installation.</p>
</li>
<li> <strong>Web page authors can embed a WMS client in a web page.</strong>
  <br>For the map above, ERDDAP is using
    <a rel="bookmark" href="https://leafletjs.com">Leaflet$unsafe{externalLinkHtml}</a>, which is a very versatile WMS client.
  Leaflet doesn't automatically deal with dimensions other than longitude and latitude
  (e.g., time), so you will have to write JavaScript (or other scripting code) to do that.
  (Adventurous JavaScript programmers can look at the Souce Code for this web page.)
  Another commonly used JavaScript WMS client is
    <a rel="bookmark" href="https://openlayers.org/">OpenLayers$unsafe{externalLinkHtml}</a>.
  <br>&nbsp;
</li>
<li> <strong>A person with a browser or a computer program can generate special WMS URLs.</strong>
  <br>For example,
  <ul>
  <li>To get the Capabilities XML file, use
    <br><a href="${capUrl}">${capUrl}</a>
  </li>
  <li>To get an image file with a map with an opaque background, use
    <br><a href="${opaqueExampleUrl}">${opaqueExampleUrl}</a>
  </li>
  <li>To get an image file with a map with a transparent background, use
    <br><a href="${transparentExampleUrl}">${transparentExampleUrl}</a>
  </li>
  </ul>
  See the
  <a href="${tErddapUrl}/wms/index.html?${defaultPIppQuery}">list
    of datasets available via WMS</a> at this ERDDAP installation.
  <br><strong>For more information about generating WMS URLs, see
    <a rel="help" href="${tErddapUrl}/wms/documentation.html">ERDDAP's WMS Documentation</a> .</strong>
  <p><strong>In practice, it is easier, more versatile,
    and more efficient to use this dataset's
    <a href="${tErddapUrl}/griddap/${datasetID}.graph">${makeAGraphLabel}</a> web page</strong>
  than to use WMS for this purpose.
  See the
    <a rel="contents" href="${tErddapUrl}/info/index.html?${defaultPIppQuery}">list
      of datasets with Make A Graph</a> at this ERDDAP installation.</p>
</li>
</ol>
@if(thisWmsClientActive && !leafletScript.isEmpty())
<script>
$unsafe{leafletScript}
</script>
@endif
</div>
`
)
