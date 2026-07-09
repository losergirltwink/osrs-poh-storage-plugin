/**
 * Receiver for the POH Tracker RuneLite plugin's webhook sync.
 *
 * Setup:
 * 1. Create (or open) the Google Sheet you want POH data written to.
 * 2. Extensions > Apps Script, delete the boilerplate, paste this file in as Code.gs.
 * 3. (Optional but recommended) Project Settings > Script Properties > add a property named
 *    SHARED_SECRET with a value only your group knows. Put the same value in the plugin's
 *    "Webhook shared secret" config field. If you skip this, anyone who obtains your Web App
 *    URL can overwrite the sheet -- the URL itself has no authentication.
 * 4. Deploy > New deployment > type "Web app". Execute as "Me", access "Anyone" (Apps Script
 *    requires this for a plugin to be able to POST to it without a Google login flow).
 * 5. Copy the deployment URL into the plugin's "Webhook URL" config field.
 *
 * Every sync POSTs the player's FULL current state (not a diff), so each sheet is cleared and
 * rewritten in full on every request. That keeps stale rows (e.g. a STASH unit that's no longer
 * built or an item removed from a container) from lingering.
 */
function doPost(e)
{
  var payload = JSON.parse(e.postData.contents);

  var expectedSecret = PropertiesService.getScriptProperties().getProperty('SHARED_SECRET');
  if (expectedSecret && payload.secret !== expectedSecret)
  {
    return jsonResponse({status: 'error', message: 'invalid secret'});
  }

  var spreadsheet = SpreadsheetApp.getActiveSpreadsheet();
  writeStashSheet(spreadsheet, payload);
  writeCostumeRoomSheet(spreadsheet, payload);

  return jsonResponse({status: 'ok'});
}

function writeStashSheet(spreadsheet, payload)
{
  var sheet = spreadsheet.getSheetByName('STASH Units') || spreadsheet.insertSheet('STASH Units');
  sheet.clear();
  sheet.appendRow(['Player', 'Last Updated', 'STASH Unit', 'Built']);

  var stashUnitsBuilt = payload.stashUnitsBuilt || {};
  var unitNames = Object.keys(stashUnitsBuilt).sort();

  var rows = unitNames.map(function(unitName)
  {
    return [payload.player, payload.timestamp, unitName, stashUnitsBuilt[unitName]];
  });

  if (rows.length > 0)
  {
    sheet.getRange(2, 1, rows.length, 4).setValues(rows);
  }
}

function writeCostumeRoomSheet(spreadsheet, payload)
{
  var sheet = spreadsheet.getSheetByName('Costume Room') || spreadsheet.insertSheet('Costume Room');
  sheet.clear();
  sheet.appendRow(['Player', 'Last Updated', 'Container', 'Item']);

  var costumeRoomItems = payload.costumeRoomItems || {};
  var rows = [];

  Object.keys(costumeRoomItems).forEach(function(container)
  {
    var items = costumeRoomItems[container];
    if (items.length === 0)
    {
      rows.push([payload.player, payload.timestamp, container, '(empty)']);
    }
    else
    {
      items.forEach(function(item)
      {
        rows.push([payload.player, payload.timestamp, container, item]);
      });
    }
  });

  if (rows.length > 0)
  {
    sheet.getRange(2, 1, rows.length, 4).setValues(rows);
  }
}

function jsonResponse(obj)
{
  return ContentService.createTextOutput(JSON.stringify(obj)).setMimeType(ContentService.MimeType.JSON);
}
