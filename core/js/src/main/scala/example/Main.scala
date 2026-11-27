package example

import scala.util.Try

import scala.scalajs.js

import example.map.{Map as MyMap}
import example.map.MapApp

@main def main(args: String*) =
  val hasDom = Try(js.Dynamic.global.document).toOption
    .map(doc => doc != js.undefined && doc != null)
    .getOrElse(false)
  // if hasDom then MyMap("test").run
  if hasDom then MapApp.start()
  else println(s"Started with args: ${args.mkString}")
