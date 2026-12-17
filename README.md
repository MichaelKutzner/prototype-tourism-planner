## Prototype Tourism Planner

This projects shows, how an interactive map can be created with [Scala.js](https://www.scala-js.org/).

This is an example for a One-to-Many use-case.
The project's intend is to get a basic idea, how Scala.js can be used with libraries like MapLibre, to generate an interactive map. Therefore the data doesn't need to be complete or up to date.

### Usage

* Start `sbt`
* Build the JavaScript code by running `runJs`

**Notice**: Scala.js requires a [Node.js](https://nodejs.org/en) installation

### Data / Tools

* Code mostly with Scala.js
    * General design is AI generated. But most backend parts are manually implemented.
* Map with MapLibre and PMTiles
* Tiles from https://basemap.de/
* Example data from https://www.alle-weihnachtsmaerkte.de
* Client code created by OpenAPI generator
* Routing requests are handled by MOTIS

### Limitations

* Due to the server side limit, POIs are grouped by state
    * Some data points are discarded, to ensure at most 128 POIs per state
* Changing the date will not immediatly send a new request. This could lead to an inconsistent view
* Some UI bugs

