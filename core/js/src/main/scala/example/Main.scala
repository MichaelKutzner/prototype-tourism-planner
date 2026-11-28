package example

import scala.util.Try

import scala.scalajs.js

import scala.concurrent.ExecutionContext.Implicits.global

import example.map.MapApp

import example.motis.client.api.RoutingApi

@main def main(args: String*) =
  val hasDom = Try(js.Dynamic.global.document).toOption
    .map(doc => doc != js.undefined && doc != null)
    .getOrElse(false)
  val backend = sttp.client4.DefaultFutureBackend()
  backend
    .send(
      RoutingApi("https://motis.routen.nrw/").plan(
        fromPlace = "51.451480, 7.014658",
        toPlace = "51.451480, 7.014658",
      ),
    )
    .andThen(resp => println(resp))
  if hasDom then MapApp.start()
  else println(s"Started with args: ${args.mkString}")
